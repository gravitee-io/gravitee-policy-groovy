/*
 * Copyright © 2015 The Gravitee team (http://gravitee.io)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.gravitee.policy.groovy.sandbox;

import groovy.lang.GroovyRuntimeException;
import groovy.lang.MetaClass;
import groovy.lang.MetaMethod;
import groovy.lang.Script;
import io.gravitee.common.util.MultiValueMap;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.codehaus.groovy.reflection.CachedMethod;
import org.codehaus.groovy.runtime.InvokerHelper;
import org.codehaus.groovy.runtime.MetaClassHelper;
import org.codehaus.groovy.runtime.MethodClosure;
import org.codehaus.groovy.runtime.ScriptBytecodeAdapter;
import org.kohsuke.groovy.sandbox.GroovyInterceptor;

/**
 * @author Jeoffrey HAEYAERT (jeoffrey.haeyaert at graviteesource.com)
 * @author GraviteeSource Team
 */
public class SecuredInterceptor extends GroovyInterceptor {

    private static final String GET_AT = "getAt";
    private static final String PUT_AT = "putAt";

    @Override
    public Object onMethodCall(Invoker invoker, Object receiver, String method, Object... args) throws Throwable {
        // The whitelisted Closure.call(..) would let a MethodClosure invoke an arbitrary target method, so re-check
        // the wrapped target. A raw MethodClosure is only reachable via asType (guarded below), so guarding the direct
        // call suffices; revisit if that stops holding.
        if (receiver instanceof MethodClosure methodClosure && isClosureInvocation(method)) {
            Object target = methodClosure.getOwner();
            String targetMethod = methodClosure.getMethod();

            if (SecuredResolver.getInstance().isMethodAllowed(target, targetMethod, args)) {
                return super.onMethodCall(invoker, receiver, method, args);
            }

            throw new SecurityException("Failed to resolve method [ " + prettyPrint(target, targetMethod, args) + " ]");
        }

        // asType(target) reaches the target constructor through trusted Groovy code, bypassing onNewInstance.
        if (isAsTypeToClass(method, args)) {
            guardAsTypeConstruction(receiver, (Class<?>) args[0]);
        }

        // A string subscript is checked according to what Groovy dispatches it to.
        if (isStringSubscript(method, args)) {
            if (dispatchesToOwnMethod(receiver, method, args)) {
                return onOwnSubscriptMethod(invoker, receiver, method, args);
            }

            if (!(receiver instanceof Map)) {
                return onStringSubscript(invoker, receiver, method, args);
            }
            // A map entry access falls through to the method rules.
        }

        // Special case to handle HttpHeaders.set(Object, Object). Fallback to original method if generic 'set' method is not allowed (or found).
        if (
            receiver instanceof MultiValueMap &&
            method.equals("put") &&
            args.length == 2 &&
            SecuredResolver.getInstance().isMethodAllowed(receiver, "set", args)
        ) {
            return super.onMethodCall(invoker, receiver, "set", args);
        }

        if (SecuredResolver.getInstance().isMethodAllowed(receiver, method, args)) {
            return super.onMethodCall(invoker, receiver, method, args);
        }

        throw new SecurityException("Failed to resolve method [ " + prettyPrint(receiver, method, args) + " ]");
    }

    @Override
    public Object onStaticCall(Invoker invoker, Class receiver, String method, Object... args) throws Throwable {
        // Defence in depth for the static DefaultGroovyMethods.asType(source, target) form.
        if (method.equals("asType") && args.length == 2 && args[1] instanceof Class<?> target) {
            guardAsTypeConstruction(args[0], target);
        }

        if (SecuredResolver.getInstance().isMethodAllowed(receiver, method, args)) {
            return super.onStaticCall(invoker, receiver, method, args);
        }

        throw new SecurityException("Failed to resolve method [ " + prettyPrint(receiver, method, args) + " ]");
    }

    @Override
    public Object onNewInstance(Invoker invoker, Class receiver, Object... args) throws Throwable {
        if (SecuredResolver.getInstance().isConstructorAllowed(receiver, args)) {
            return super.onNewInstance(invoker, receiver, args);
        }

        throw new SecurityException("Failed to resolve constructor [" + prettyPrint(receiver, "<init>", args) + "]");
    }

    @Override
    public Object onSuperCall(Invoker invoker, Class senderType, Object receiver, String method, Object... args) throws Throwable {
        if (SecuredResolver.getInstance().isMethodAllowed(receiver, method, args)) {
            // groovy-sandbox's default super-call dispatch resolves the method against
            // senderType.getSuperclass(). Since Groovy 4 the meta method index for super calls became
            // strict (methodsForSuper(sender) only holds sender's super methods), so passing the
            // superclass fails to resolve inherited methods (MissingMethodException). Invoke the super
            // method ourselves using senderType so resolution starts at the proper superclass.
            try {
                MetaClass metaClass = InvokerHelper.getMetaClass(receiver.getClass());
                return metaClass.invokeMethod(senderType, receiver, method, args, true, true);
            } catch (GroovyRuntimeException gre) {
                throw ScriptBytecodeAdapter.unwrap(gre);
            }
        }

        throw new SecurityException("Failed to resolve method [ " + prettyPrint(receiver, method, args) + " ]");
    }

    @Override
    public void onSuperConstructor(Invoker invoker, Class receiver, Object... args) throws Throwable {
        if (SecuredResolver.getInstance().isConstructorAllowed(receiver, args)) {
            super.onSuperConstructor(invoker, receiver, args);
        } else {
            throw new SecurityException("Failed to resolve constructor [" + prettyPrint(receiver, "<init>", args) + "]");
        }
    }

    @Override
    public Object onGetProperty(Invoker invoker, Object receiver, String property) throws Throwable {
        checkGetProperty(receiver, property);

        return super.onGetProperty(invoker, receiver, property);
    }

    @Override
    public Object onSetProperty(Invoker invoker, Object receiver, String property, Object value) throws Throwable {
        checkSetProperty(receiver, property, value);

        return super.onSetProperty(invoker, receiver, property, value);
    }

    private void checkGetProperty(Object receiver, String property) {
        if (isScriptVariable(receiver, property) || SecuredResolver.getInstance().isGetPropertyAllowed(receiver, property)) {
            return;
        }

        throw new SecurityException("Failed to resolve getter method or field [" + prettyPrint(receiver, property) + "]");
    }

    private void checkSetProperty(Object receiver, String property, Object value) {
        if (isScriptVariable(receiver, property) || SecuredResolver.getInstance().isSetPropertyAllowed(receiver, property, value)) {
            return;
        }

        throw new SecurityException("Failed to resolve setter method or field [" + prettyPrint(receiver, property, value) + "]");
    }

    private static boolean isScriptVariable(Object receiver, String property) {
        return receiver instanceof Script && !property.equals("binding") && !property.equals("metaClass");
    }

    @Override
    public Object onGetAttribute(Invoker invoker, Object receiver, String attribute) throws Throwable {
        if (SecuredResolver.getInstance().isGetPropertyAllowed(receiver, attribute)) {
            return super.onGetAttribute(invoker, receiver, attribute);
        }

        throw new SecurityException("Failed to get field [" + prettyPrint(receiver, attribute) + "]");
    }

    @Override
    public Object onSetAttribute(Invoker invoker, Object receiver, String attribute, Object value) throws Throwable {
        if (SecuredResolver.getInstance().isSetPropertyAllowed(receiver, attribute, value)) {
            return super.onSetAttribute(invoker, receiver, attribute, value);
        }

        throw new SecurityException("Failed to set field [" + prettyPrint(receiver, attribute, value) + "]");
    }

    @Override
    public Object onGetArray(Invoker invoker, Object receiver, Object index) throws Throwable {
        if (isArrayAccess(receiver, index)) {
            return super.onGetArray(invoker, receiver, index);
        }

        return onMethodCall(invoker, receiver, GET_AT, index);
    }

    @Override
    public Object onSetArray(Invoker invoker, Object receiver, Object index, Object value) throws Throwable {
        if (isArrayAccess(receiver, index)) {
            return super.onSetArray(invoker, receiver, index, value);
        }

        return onMethodCall(invoker, receiver, PUT_AT, index, value);
    }

    private String prettyPrint(Object receiver, String method, Object... args) {
        return (
            (receiver instanceof Class<?> ? receiver : receiver.getClass()) +
            " " +
            method +
            " " +
            Arrays.asList(args)
                .stream()
                .map(arg -> arg == null ? Object.class.getCanonicalName() : arg.getClass().getCanonicalName())
                .collect(Collectors.joining(" "))
        );
    }

    private boolean isArrayAccess(Object receiver, Object index) {
        return (receiver.getClass().isArray() || List.class.isAssignableFrom(receiver.getClass())) && index instanceof Integer;
    }

    private static boolean isStringSubscript(String method, Object[] args) {
        return (
            (method.equals(GET_AT) && args.length == 1 && args[0] instanceof CharSequence) ||
            (method.equals(PUT_AT) && args.length == 2 && args[0] instanceof CharSequence)
        );
    }

    /**
     * Whether Groovy runs a getAt/putAt declared by the receiver's class (such as the bindable headers' getAt) rather
     * than a default Groovy method (DGM). Only the declared one has to be allowed then, whatever the DGM rules say.
     */
    private static boolean dispatchesToOwnMethod(Object receiver, String method, Object[] args) {
        MetaMethod target = InvokerHelper.getMetaClass(receiver).pickMethod(method, MetaClassHelper.convertToTypeArray(args));

        return target instanceof CachedMethod;
    }

    private Object onOwnSubscriptMethod(Invoker invoker, Object receiver, String method, Object[] args) throws Throwable {
        if (SecuredResolver.getInstance().isOwnMethodAllowed(receiver, method, args)) {
            return super.onMethodCall(invoker, receiver, method, args);
        }

        throw new SecurityException("Failed to resolve method [ " + prettyPrint(receiver, method, args) + " ]");
    }

    /**
     * Applies the property rules to {@code receiver[name]}, then dispatches with the name rendered once, so the name
     * checked is the name accessed.
     */
    private Object onStringSubscript(Invoker invoker, Object receiver, String method, Object[] args) throws Throwable {
        String name = args[0].toString();

        if (method.equals(GET_AT)) {
            checkSubscriptGet(receiver, name);
            return super.onMethodCall(invoker, receiver, method, name);
        }

        checkSetProperty(receiver, name, args[1]);
        return super.onMethodCall(invoker, receiver, method, name, args[1]);
    }

    /**
     * On a collection, getAt(String) reads the property from every element (spread), so each element must allow it.
     */
    private void checkSubscriptGet(Object receiver, String name) {
        if (receiver instanceof Collection<?> collection) {
            for (Object element : collection) {
                checkSpreadElementGet(element, name);
            }
            return;
        }

        checkGetProperty(receiver, name);
    }

    /**
     * Mirrors how Groovy reads a property from one spread element: a map yields its entry, a nested collection
     * without such a property of its own spreads again, anything else follows the property rules.
     */
    private void checkSpreadElementGet(Object element, String name) {
        if (element == null || element instanceof Map) {
            return;
        }

        if (element instanceof Collection<?> && !hasOwnProperty(element, name)) {
            checkSubscriptGet(element, name);
            return;
        }

        checkGetProperty(element, name);
    }

    /**
     * Any declared field counts, whatever its visibility, so a nested collection's own state is never mistaken for a
     * spread.
     */
    private static boolean hasOwnProperty(Object object, String name) {
        if (InvokerHelper.getMetaClass(object).hasProperty(object, name) != null) {
            return true;
        }

        for (Class<?> type = object.getClass(); type != null; type = type.getSuperclass()) {
            try {
                type.getDeclaredField(name);
                return true;
            } catch (NoSuchFieldException e) {
                // Not declared at this level, keep looking up the hierarchy.
            }
        }

        return false;
    }

    private static boolean isClosureInvocation(String method) {
        return method.equals("call") || method.equals("doCall");
    }

    private static boolean isAsTypeToClass(String method, Object[] args) {
        return method.equals("asType") && args.length == 1 && args[0] instanceof Class<?>;
    }

    /**
     * Rejects an {@code asType} conversion that would instantiate a non-whitelisted target. Conversions that do not
     * reach an arbitrary constructor are left alone: a source already matching the target, coercion to an interface,
     * array, primitive, enum or Number / CharSequence value type, and the standard {@code java.util} collection and
     * map targets Groovy knows how to build. Any other concrete target is authorised like a {@code new}.
     */
    private void guardAsTypeConstruction(Object source, Class<?> target) {
        // No construction happens when the source already matches the target (castToType returns it unchanged).
        if (target.isInstance(source)) {
            return;
        }

        if (reachesConstructorViaAsType(target) && !SecuredResolver.getInstance().isAsTypeConstructionAllowed(target)) {
            throw new SecurityException("Failed to resolve constructor [" + prettyPrint(target, "<init>", source) + "]");
        }
    }

    private static boolean reachesConstructorViaAsType(Class<?> target) {
        return !(
            target == null ||
            target.isInterface() ||
            target.isArray() ||
            target.isPrimitive() ||
            target.isEnum() ||
            Number.class.isAssignableFrom(target) ||
            CharSequence.class.isAssignableFrom(target) ||
            Boolean.class == target ||
            Character.class == target ||
            isStandardJdkCollection(target)
        );
    }

    private static boolean isStandardJdkCollection(Class<?> target) {
        return (
            (Collection.class.isAssignableFrom(target) || Map.class.isAssignableFrom(target)) && "java.util".equals(target.getPackageName())
        );
    }
}
