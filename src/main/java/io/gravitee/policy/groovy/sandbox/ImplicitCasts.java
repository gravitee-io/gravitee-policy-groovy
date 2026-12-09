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

import groovy.lang.Closure;
import groovy.lang.GroovySystem;
import groovy.lang.MetaClass;
import groovy.lang.MetaClassImpl;
import groovy.lang.MetaProperty;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Map;
import java.util.stream.BaseStream;
import org.codehaus.groovy.runtime.InvokerHelper;

/**
 * Authorises the constructors Groovy calls on its own when it converts a value to the declared type of its destination
 * (a typed variable, field, property, return value or parameter default, see
 * {@code DefaultTypeTransformation.castToType}). Converting a list, an array or a map to a class calls one of its
 * constructors, and converting a map to a script class then writes each entry as a property, which converts again.
 * <p/>
 * The check never converts anything itself: it only refuses a conversion that would reach a constructor or a property
 * write the sandbox does not allow, and lets Groovy run every other one as usual.
 */
final class ImplicitCasts {

    private ImplicitCasts() {}

    /**
     * Refuses the conversion of {@code value} to {@code type} if Groovy would run a constructor the sandbox does not
     * allow to do it.
     */
    static void check(Class<?> type, Object value) {
        if (isTrivial(type, value)) {
            return;
        }

        if (type.isArray()) {
            // Each element is converted to the component type.
            checkElements(type.getComponentType(), value);
            return;
        }

        if (Collection.class.isAssignableFrom(type) && isCopiedIntoNewCollection(value)) {
            // Groovy instantiates the target collection with its no-arg constructor, then copies the elements.
            if (!Modifier.isAbstract(type.getModifiers())) {
                requireConstructor(type, value);
            }
            return;
        }

        if (value instanceof Closure<?>) {
            // Coercing a closure to an abstract class instantiates that class.
            if (!type.isInterface() && Modifier.isAbstract(type.getModifiers()) && !resolver().isAsTypeConstructionAllowed(type)) {
                throw refused(type, value);
            }
            return;
        }

        if (type.isInterface() || Modifier.isAbstract(type.getModifiers())) {
            return;
        }

        if (value instanceof Map<?, ?> map) {
            // A map is either handed to a constructor taking it, or used as named arguments (no-arg constructor, then
            // one property write per entry).
            if (!resolver().isConstructorAllowed(type, map)) {
                throw refused(type, value);
            }
            checkNamedArguments(type, map);
            return;
        }

        Object[] elements = positionalArguments(value);

        if (elements != null) {
            // Groovy first tries a constructor taking the elements, then one taking the whole value.
            Object[] arguments = hasConstructor(type, elements) ? elements : new Object[] { value };
            if (!resolver().isConstructorAllowed(type, arguments)) {
                throw refused(type, value);
            }
        }
    }

    /**
     * Checks that writing {@code value} to the property {@code name} of {@code receiver} (an instance, or a class for a
     * static property) does not convert it through a constructor the sandbox does not allow.
     */
    static void checkPropertyWrite(Object receiver, String name, Object value) {
        if (receiver == null || receiver instanceof Map) {
            // A map stores the value as is.
            return;
        }

        check(propertyType(receiver, name), value);
    }

    /**
     * Same as {@link #checkPropertyWrite} for a direct field write ({@code receiver.@name = value}).
     */
    static void checkFieldWrite(Object receiver, String name, Object value) {
        if (receiver == null) {
            return;
        }

        Field field = findField(receiver instanceof Class<?> clazz ? clazz : receiver.getClass(), name);

        if (field != null) {
            check(field.getType(), value);
        }
    }

    /**
     * A script class built from a map receives its entries as property writes, outside the sandbox's interception.
     */
    static void checkNamedArguments(Class<?> type, Map<?, ?> namedArguments) {
        if (!SandboxClassLoader.isScriptClass(type) || hasMapConstructor(type, namedArguments)) {
            return;
        }

        for (Map.Entry<?, ?> entry : namedArguments.entrySet()) {
            String name = String.valueOf(entry.getKey());

            if (!resolver().isInstancePropertyWriteAllowed(type, name, entry.getValue())) {
                throw new SecurityException("Failed to resolve setter method or field [" + type.getName() + " " + name + "]");
            }

            check(propertyType(type, name), entry.getValue());
        }
    }

    private static boolean isTrivial(Class<?> type, Object value) {
        return (
            value == null ||
            type == null ||
            type == Object.class ||
            type.isInstance(value) ||
            type.isPrimitive() ||
            type.isEnum() ||
            type == String.class ||
            type == Class.class ||
            type == Boolean.class ||
            type == Character.class ||
            // Groovy converts to a number type without calling any constructor.
            Number.class.isAssignableFrom(type) ||
            // The standard collections and maps are safe to build, as groovy-sandbox already considers.
            ((Collection.class.isAssignableFrom(type) || Map.class.isAssignableFrom(type)) && "java.util".equals(type.getPackageName()))
        );
    }

    private static boolean isCopiedIntoNewCollection(Object value) {
        return (
            value.getClass().isArray() ||
            value instanceof BaseStream<?, ?> ||
            (value instanceof Iterable<?> && !(value instanceof Collection<?>))
        );
    }

    private static void checkElements(Class<?> componentType, Object value) {
        if (value instanceof Collection<?> collection) {
            for (Object element : collection) {
                check(componentType, element);
            }
        } else if (value.getClass().isArray()) {
            for (int i = 0; i < Array.getLength(value); i++) {
                check(componentType, Array.get(value, i));
            }
        }
    }

    private static Object[] positionalArguments(Object value) {
        if (value instanceof Collection<?> collection) {
            return collection.toArray();
        }

        if (value instanceof Object[] array) {
            return array;
        }

        return null;
    }

    private static void requireConstructor(Class<?> type, Object value) {
        if (!resolver().isConstructorAllowed(type)) {
            throw refused(type, value);
        }
    }

    private static boolean hasConstructor(Class<?> type, Object[] arguments) {
        MetaClass metaClass = GroovySystem.getMetaClassRegistry().getMetaClass(type);

        // Without Groovy's own resolution, assume the elements are used: the decision then fails closed.
        return !(metaClass instanceof MetaClassImpl impl) || impl.retrieveConstructor(arguments.clone()) != null;
    }

    private static boolean hasMapConstructor(Class<?> type, Map<?, ?> map) {
        MetaClass metaClass = GroovySystem.getMetaClassRegistry().getMetaClass(type);

        if (!(metaClass instanceof MetaClassImpl impl)) {
            return false;
        }

        // A constructor resolved for the map itself, not the named-argument fallback, takes the map as its argument.
        var constructor = impl.retrieveConstructor(new Object[] { map });
        return constructor instanceof MetaClassImpl.MetaConstructor metaConstructor && !metaConstructor.isBeanConstructor();
    }

    /**
     * The declared type of a property, through which Groovy converts the value written to it.
     */
    private static Class<?> propertyType(Object receiver, String name) {
        Class<?> clazz = receiver instanceof Class<?> c ? c : receiver.getClass();
        MetaClass metaClass = receiver instanceof Class<?> c
            ? GroovySystem.getMetaClassRegistry().getMetaClass(c)
            : InvokerHelper.getMetaClass(receiver);

        MetaProperty property = metaClass.getMetaProperty(name);

        if (property != null) {
            return property.getType();
        }

        Field field = findField(clazz, name);
        return field != null ? field.getType() : null;
    }

    private static Field findField(Class<?> clazz, String name) {
        for (Class<?> type = clazz; type != null; type = type.getSuperclass()) {
            try {
                return type.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                // Not declared at this level, keep looking up the hierarchy.
            }
        }

        return null;
    }

    private static SecuredResolver resolver() {
        return SecuredResolver.getInstance();
    }

    private static SecurityException refused(Class<?> type, Object value) {
        return new SecurityException("Failed to resolve constructor [" + type.getName() + " <init> " + value.getClass().getName() + "]");
    }
}
