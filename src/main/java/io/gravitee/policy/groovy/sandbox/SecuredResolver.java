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

import static java.util.Collections.emptyList;

import groovy.lang.Closure;
import groovy.lang.GString;
import groovy.lang.GroovyObject;
import groovy.lang.Script;
import io.gravitee.common.util.EnvironmentUtils;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.reflect.ConstructorUtils;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.apache.commons.lang3.reflect.MethodUtils;
import org.apache.groovy.dateutil.extensions.DateUtilExtensions;
import org.apache.groovy.dateutil.extensions.DateUtilStaticExtensions;
import org.codehaus.groovy.runtime.DateGroovyMethods;
import org.codehaus.groovy.runtime.DefaultGroovyMethods;
import org.codehaus.groovy.runtime.EncodingGroovyMethods;
import org.codehaus.groovy.runtime.StringGroovyMethods;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Environment;
import org.springframework.lang.Nullable;
import org.springframework.util.ClassUtils;

/**
 * The {@link SecuredResolver} is a thread-safe singleton class which can be used by any {@link org.kohsuke.groovy.sandbox.GroovyInterceptor} to determine if a method, field, constructor, ... is allowed.
 * <p/>
 * By default, the whitelisted methods, constructors, fields and annotations are loaded from groovy-whitelist file located in the classpath.
 * The list can be either replaced or completed specifying a 'groovy.whitelist.list' configuration (array).
 *
 * @author Jeoffrey HAEYAERT (jeoffrey.haeyaert at graviteesource.com)
 * @author GraviteeSource Team
 */
@Slf4j
public class SecuredResolver {

    static final String WHITELIST_MODE = "append";
    static final String WHITELIST_MODE_KEY = "groovy.whitelist.mode";
    static final String WHITELIST_LIST_KEY = "groovy.whitelist.list";
    static final String WHITELIST_METHOD_PREFIX = "method ";
    static final String WHITELIST_FIELD_PREFIX = "field ";
    static final String WHITELIST_CLASS_PREFIX = "class ";
    static final String WHITELIST_CONSTRUCTOR_PREFIX = "new ";
    static final String WHITELIST_ANNOTATION_PREFIX = "annotation ";

    // Specific groovy methods on numbers.
    private static final Set<String> NUMBER_MATH_METHOD_NAMES = new HashSet<>(
        Arrays.asList(
            "plus",
            "minus",
            "multiply",
            "div",
            "compareTo",
            "or",
            "and",
            "xor",
            "intdiv",
            "mod",
            "leftShift",
            "rightShift",
            "rightShiftUnsigned"
        )
    );

    // Default groovy method classes.
    private static final Class<?>[] DGM_CLASSES = {
        DefaultGroovyMethods.class,
        StringGroovyMethods.class,
        EncodingGroovyMethods.class,
        DateGroovyMethods.class,
        DateUtilExtensions.class,
        DateUtilStaticExtensions.class,
    };

    private static final List<String> ALLOWED_ARRAY_NATIVE_METHODS = Arrays.asList("getAt", "putAt", "getLength");

    private static final Object[] NO_VALUES = {};

    /**
     * What a cached decision answers. Each check has its own kind, so two checks of the same member never share a
     * decision.
     */
    private enum Check {
        METHOD,
        OWN_METHOD,
        SUPER_METHOD,
        CONSTRUCTOR,
        AS_TYPE_CONSTRUCTION,
        READ,
        WRITE,
    }

    /**
     * Identifies a decision within one class (the receiving class is the ClassValue key, so it does not appear here).
     * {@code onInstance} tells an access on an instance from a static one, which Groovy resolves differently.
     */
    private record Decision(Check check, boolean onInstance, String member, List<Class<?>> argumentTypes) {
        static Decision of(Check check, boolean onInstance, String member, Class<?>... argumentTypes) {
            return new Decision(check, onInstance, member, List.of(argumentTypes));
        }
    }

    /**
     * The two directions of a property access, with the members Groovy runs for each: the accessors of the property,
     * and the generic handler a class may declare for every name.
     */
    private enum PropertyAccess {
        READ(Check.READ, "getProperty", "get", new Class<?>[] { String.class }) {
            @Override
            boolean isAccessor(Method method, String propertyName) {
                String capitalized = StringUtils.capitalize(propertyName);
                return (
                    method.getParameterCount() == 0 &&
                    (method.getName().equals("get" + capitalized) ||
                        method.getName().equals("get" + propertyName) ||
                        method.getName().equals("is" + capitalized))
                );
            }
        },
        WRITE(Check.WRITE, "setProperty", "set", new Class<?>[] { String.class, Object.class }) {
            @Override
            boolean isAccessor(Method method, String propertyName) {
                return (
                    method.getParameterCount() == 1 &&
                    (method.getName().equals("set" + StringUtils.capitalize(propertyName)) || method.getName().equals("set" + propertyName))
                );
            }
        };

        final Check check;
        final String handler;
        final String genericAccessor;
        final Class<?>[] handlerParameters;

        PropertyAccess(Check check, String handler, String genericAccessor, Class<?>[] handlerParameters) {
            this.check = check;
            this.handler = handler;
            this.genericAccessor = genericAccessor;
            this.handlerParameters = handlerParameters;
        }

        /**
         * Whether the method is one Groovy may run to access the property in this direction.
         */
        abstract boolean isAccessor(Method method, String propertyName);
    }

    private static Map<Class<?>, List<Method>> methodsByType;
    private static Map<Class<?>, List<Field>> fieldsByType;
    private static Map<Class<?>, List<Constructor<?>>> constructorsByType;
    private static Set<Class<?>> annotations;

    private final Map<Class<?>, List<Method>> methodsByTypeAndSuperTypes;
    /**
     * Decisions already taken, keyed first by the receiving class itself. A ClassValue keys by identity, so two classes
     * sharing a name (such as classes of two scripts) cannot inherit each other's decisions, and it holds nothing
     * strongly, so a redeployed classloader is still collected.
     */
    private final ClassValue<Map<Decision, Boolean>> resolved = new ClassValue<>() {
        @Override
        protected Map<Decision, Boolean> computeValue(Class<?> type) {
            return new ConcurrentHashMap<>();
        }
    };

    private static SecuredResolver instance;

    public static synchronized void initialize(@Nullable Environment environment) {
        if (!isInitialized()) {
            loadWhitelist(environment);
            instance = new SecuredResolver();
        }
    }

    public static synchronized boolean isInitialized() {
        return instance != null;
    }

    public static synchronized void destroy() {
        if (isInitialized()) {
            methodsByType.clear();
            fieldsByType.clear();
            constructorsByType.clear();
            annotations.clear();
            instance = null;
        }
    }

    public static SecuredResolver getInstance() {
        if (!isInitialized()) {
            initialize(null);
        }

        return instance;
    }

    private SecuredResolver() {
        methodsByTypeAndSuperTypes = new ConcurrentHashMap<>();
    }

    public boolean isAnnotationAllowed(String name) {
        // We only have an annotation name. Just try to find corresponding annotation testing all combinations.
        return annotations
            .stream()
            .anyMatch(
                aClass ->
                    aClass.getCanonicalName().equals(name) ||
                    aClass.getName().equals(name) ||
                    aClass.getSimpleName().equals(name) ||
                    aClass.getTypeName().equals(name)
            );
    }

    public boolean isConstructorAllowed(Class<?> clazz, Object... constructorArgs) {
        Class<?>[] argumentClasses = getClasses(constructorArgs);

        return decide(
            clazz,
            Decision.of(Check.CONSTRUCTOR, false, "<init>", argumentClasses),
            () ->
                isGroovyScriptDefinedClass(clazz) ||
                constructorsByType
                    .getOrDefault(clazz, emptyList())
                    .contains(ConstructorUtils.getMatchingAccessibleConstructor(clazz, argumentClasses))
        );
    }

    /**
     * Whether {@code asType} may instantiate the given target. The constructor it calls depends on the
     * source's elements, so the target is allowed only when it is script-defined or every declared constructor is
     * whitelisted: a partly whitelisted class would otherwise be reachable through its non-whitelisted constructors.
     */
    public boolean isAsTypeConstructionAllowed(Class<?> target) {
        return decide(
            target,
            Decision.of(Check.AS_TYPE_CONSTRUCTION, false, "<init>"),
            () -> isGroovyScriptDefinedClass(target) || hasOnlyWhitelistedConstructors(target)
        );
    }

    private boolean hasOnlyWhitelistedConstructors(Class<?> target) {
        Constructor<?>[] constructors = target.getDeclaredConstructors();
        List<Constructor<?>> whitelisted = constructorsByType.getOrDefault(target, emptyList());

        return constructors.length > 0 && Arrays.stream(constructors).allMatch(whitelisted::contains);
    }

    private boolean isFieldAllowed(Class<?> objectClass, String propertyName) {
        Field field = FieldUtils.getDeclaredField(objectClass, propertyName);

        return field != null && getAllowedFields(objectClass).contains(field);
    }

    /**
     * Whether the property may be read from the receiver: an instance, or a class for a static property.
     */
    public boolean isGetPropertyAllowed(Object object, String propertyName) {
        return isPropertyAllowed(object, !(object instanceof Class<?>), propertyName, PropertyAccess.READ, NO_VALUES);
    }

    /**
     * Whether the property may be written to the receiver: an instance, or a class for a static property.
     */
    public boolean isSetPropertyAllowed(Object object, String propertyName, Object propertyValue) {
        return isPropertyAllowed(object, !(object instanceof Class<?>), propertyName, PropertyAccess.WRITE, new Object[] { propertyValue });
    }

    /**
     * Whether the property may be written to an instance of the given class, as Groovy does with named arguments once
     * it has built the instance.
     */
    public boolean isInstancePropertyWriteAllowed(Class<?> type, String propertyName, Object propertyValue) {
        return isPropertyAllowed(type, true, propertyName, PropertyAccess.WRITE, new Object[] { propertyValue });
    }

    private boolean isPropertyAllowed(Object receiver, boolean onInstance, String propertyName, PropertyAccess access, Object[] values) {
        Class<?> objectClass = receiverClass(receiver);
        Class<?>[] valueClasses = getClasses(values);

        return decide(objectClass, Decision.of(access.check, onInstance, propertyName, valueClasses), () -> {
            if (onInstance && javaPropertyHandler(objectClass, access) != null) {
                // Every access of that direction on such an object runs that Java method, whatever the name.
                return isMethodAllowed(receiver, access.handler, prepend(propertyName, values));
            }

            return (
                isScriptDeclaredProperty(objectClass, propertyName, access) ||
                isAccessorAllowed(receiver, propertyName, access, values) ||
                isFieldAllowed(objectClass, propertyName)
            );
        });
    }

    /**
     * Whether one of the accessors Groovy recognises for the property, in that direction, is allowed.
     */
    private boolean isAccessorAllowed(Object receiver, String propertyName, PropertyAccess access, Object[] values) {
        String capitalized = StringUtils.capitalize(propertyName);

        if (access == PropertyAccess.READ) {
            return isMethodAllowed(receiver, "get" + capitalized) || isMethodAllowed(receiver, "is" + capitalized);
        }

        return isMethodAllowed(receiver, "set" + capitalized, values);
    }

    public boolean isMethodAllowed(Object object, String methodName, Object... methodArgs) {
        Class<?> objectClass = receiverClass(object);
        Class<?>[] argumentClasses = getClasses(methodArgs);
        boolean onInstance = !(object instanceof Class<?>);

        return decide(
            objectClass,
            Decision.of(Check.METHOD, onInstance, methodName, argumentClasses),
            () ->
                // Synthetic methods like Integer.plus(Integer).
                (object instanceof Number && NUMBER_MATH_METHOD_NAMES.contains(methodName)) ||
                isMethodAllowed(objectClass, methodName, argumentClasses) ||
                isDGMAllowed(objectClass, methodName, argumentClasses)
        );
    }

    /**
     * Whether the receiver's own class hierarchy declares an allowed method of this name, without falling back to the
     * default Groovy methods (DGM). Distinguishes a class's own {@code getAt}/{@code putAt} from the generic DGM ones.
     */
    public boolean isOwnMethodAllowed(Object object, String methodName, Object... methodArgs) {
        Class<?> objectClass = receiverClass(object);
        Class<?>[] argumentClasses = getClasses(methodArgs);
        boolean onInstance = !(object instanceof Class<?>);

        return decide(objectClass, Decision.of(Check.OWN_METHOD, onInstance, methodName, argumentClasses), () ->
            isMethodAllowed(objectClass, methodName, argumentClasses)
        );
    }

    /**
     * Whether {@code super.methodName(args)} may run from a subclass of {@code superclass}. The method that runs is
     * the one {@code superclass} declares or inherits, never an override of the calling class, so the decision is
     * taken on {@code superclass} alone. A method written by a script, whatever its visibility, stays allowed.
     */
    public boolean isSuperMethodAllowed(Class<?> superclass, String methodName, Object... methodArgs) {
        if (superclass == null) {
            return false;
        }

        Class<?>[] argumentClasses = getClasses(methodArgs);

        return decide(superclass, Decision.of(Check.SUPER_METHOD, true, methodName, argumentClasses), () -> {
            Method target = findMethodInHierarchy(superclass, methodName, argumentClasses);

            return (
                (target != null && isGroovyScriptDefinedMethod(target)) ||
                isMethodAllowed(superclass, methodName, argumentClasses) ||
                isDGMAllowed(superclass, methodName, argumentClasses)
            );
        });
    }

    /**
     * The method of that name a call on {@code clazz} would run, whatever its visibility (a super call may reach a
     * protected method).
     */
    private static Method findMethodInHierarchy(Class<?> clazz, String methodName, Class<?>[] argumentClasses) {
        try {
            return MethodUtils.getMatchingMethod(clazz, methodName, argumentClasses);
        } catch (RuntimeException e) {
            // Ambiguous or inaccessible: no script method is trusted on that basis.
            return null;
        }
    }

    private boolean isMethodAllowed(Class<?> clazz, String methodName, Class<?>[] argumentClasses) {
        if (clazz == null) {
            return false;
        }

        Method method = getMatchingAccessibleMethod(clazz, methodName, argumentClasses);

        if (method != null && (isGroovyScriptDefinedMethod(method) || getAllowedMethods(clazz).contains(method))) {
            // Allow method if directly defined in the script or if the method is explicitly allowed.
            return true;
        }

        // Try to find allowed method from super type.
        if (isMethodAllowed(clazz.getSuperclass(), methodName, argumentClasses)) {
            return true;
        }

        // Try to find allowed method from all interfaces.
        Class<?>[] interfaces = ClassUtils.getAllInterfacesForClass(clazz);
        for (Class<?> c : interfaces) {
            if (c != clazz && isMethodAllowed(c, methodName, argumentClasses)) {
                return true;
            }
        }

        return false;
    }

    private Method getMatchingAccessibleMethod(Class<?> clazz, String methodName, Class<?>[] argumentClasses) {
        try {
            return MethodUtils.getMatchingAccessibleMethod(clazz, methodName, argumentClasses);
        } catch (InaccessibleObjectException e) {
            return getMatchingAccessibleMethod(clazz.getSuperclass(), methodName, argumentClasses);
        }
    }

    private boolean isDGMAllowed(Class<?> clazz, String methodName, Class<?>[] argumentClasses) {
        Class<?>[] selfArgs = new Class[argumentClasses.length + 1];
        selfArgs[0] = clazz;
        System.arraycopy(argumentClasses, 0, selfArgs, 1, argumentClasses.length);

        if (clazz.isArray() && ALLOWED_ARRAY_NATIVE_METHODS.contains(methodName)) {
            // Groovy allows to call getAt(int) on an array (not a list which is handled by DGM classes).
            // array.getAt(0) is equivalent to array[0], so we mut allow the call.
            // Ex: "a b c".split(" ").getAt(2) -> split call return an array !
            return true;
        }

        // Try to find allowed method from default groovy methods.
        for (Class<?> dgmClass : DGM_CLASSES) {
            Method method = getMatchingAccessibleMethod(dgmClass, methodName, selfArgs);

            if (method != null && getAllowedMethods(dgmClass).contains(method)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Indicates if the specified class has been defined in a Groovy script.
     * For that, class must have been compiled by the sandbox's own class loader (see {@link SandboxClassLoader}) and must not
     * be assignable to {@link Script} class (which means the class is the compiled script himself).
     *
     * For example, the following Groovy script will contains a <code>User</code> class which will be considered as a Groovy script defined class:
     * <pre>
     *     class User {
     *         String name
     *     }
     *
     *     def user = new User()
     * </pre>
     *
     * @param clazz the class to check.
     * @return <code>true</code> if the class has been declared in a Groovy script, <code>false</code> else.
     */
    private boolean isGroovyScriptDefinedClass(Class<?> clazz) {
        return SandboxClassLoader.isScriptClass(clazz) && !Script.class.isAssignableFrom(clazz);
    }

    /**
     * Whether a property of the given class resolves, in that direction, to a member a script wrote: a field, an
     * accessor of that direction or a dynamic property handler declared by one of its script classes. Members a script
     * class inherits from a Java class are not covered and follow the whitelist, exactly as on that Java class, and a
     * script member does not cover them either: a property Groovy may resolve to an inherited Java field or accessor
     * of that direction is never decided here.
     * <p/>
     * A closure keeps resolving any name, as before: Groovy looks it up on the closure's owner and delegate.
     * <p/>
     * A name only handled dynamically ({@code propertyMissing} and the like) is not trusted when a Java class of the
     * hierarchy offers a generic accessor ({@code get(String)} / {@code set(String, Object)}): Groovy tries that one
     * first.
     */
    private boolean isScriptDeclaredProperty(Class<?> clazz, String propertyName, PropertyAccess access) {
        if (Closure.class.isAssignableFrom(clazz)) {
            return isGroovyScriptDefinedClass(clazz);
        }

        Set<Class<?>> scriptTypes = scriptTypesOf(clazz);

        if (scriptTypes.isEmpty() || reachesJavaMember(clazz, propertyName, access)) {
            return false;
        }

        boolean dynamic = false;

        for (Class<?> type : scriptTypes) {
            if (declaresField(type, propertyName) || declaresAccessor(type, propertyName, access)) {
                return true;
            }

            dynamic |=
                declaresMethod(type, "propertyMissing", 1) ||
                declaresMethod(type, "propertyMissing", 2) ||
                declaresMethod(type, "getProperty", 1) ||
                declaresMethod(type, "setProperty", 2);
        }

        return dynamic && javaMethod(clazz, access.genericAccessor, access.handlerParameters) == null;
    }

    /**
     * Whether Groovy may resolve the property, in that direction, to a field or an accessor declared by a Java class of
     * the hierarchy: the closest declaration of each name wins, as an override or a hiding field would.
     */
    private boolean reachesJavaMember(Class<?> clazz, String propertyName, PropertyAccess access) {
        for (Class<?> type = clazz; type != null; type = type.getSuperclass()) {
            if (declaresField(type, propertyName)) {
                if (!isGroovyScriptDefinedClass(type)) {
                    return true;
                }
                break;
            }
        }

        Set<String> overridden = new HashSet<>();

        for (Class<?> type = clazz; type != null; type = type.getSuperclass()) {
            for (Method method : type.getDeclaredMethods()) {
                if (!method.isSynthetic() && access.isAccessor(method, propertyName) && overridden.add(signature(method))) {
                    if (!isGroovyScriptDefinedClass(type)) {
                        return true;
                    }
                }
            }
        }

        // Default accessors of the Java interfaces the class implements.
        for (Method method : clazz.getMethods()) {
            if (
                access.isAccessor(method, propertyName) &&
                !overridden.contains(signature(method)) &&
                !isGroovyScriptDefinedClass(method.getDeclaringClass())
            ) {
                return true;
            }
        }

        return false;
    }

    private static String signature(Method method) {
        return method.getName() + Arrays.toString(method.getParameterTypes());
    }

    /**
     * The {@code getProperty(String)} (or {@code setProperty(String, Object)}) a Java class of the hierarchy declares
     * in place of the default one of {@link GroovyObject}, if any. Groovy hands every property read (or write) of
     * the object to it.
     */
    private Method javaPropertyHandler(Class<?> clazz, PropertyAccess access) {
        // A closure resolves names against its owner and delegate, which the sandbox checks on their own.
        if (!GroovyObject.class.isAssignableFrom(clazz) || !isGroovyScriptDefinedClass(clazz) || Closure.class.isAssignableFrom(clazz)) {
            return null;
        }

        return javaMethod(clazz, access.handler, access.handlerParameters);
    }

    /**
     * The public method of that signature, unless it is written by a script or is the default of
     * {@link GroovyObject}.
     */
    private Method javaMethod(Class<?> clazz, String name, Class<?>[] parameterTypes) {
        try {
            Method method = clazz.getMethod(name, parameterTypes);
            Class<?> declaringClass = method.getDeclaringClass();

            return declaringClass == GroovyObject.class || isGroovyScriptDefinedClass(declaringClass) ? null : method;
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    /**
     * The script classes a class is made of: itself and its superclasses up to the first Java one, and the script
     * interfaces they implement (whose constants a property read reaches).
     */
    private Set<Class<?>> scriptTypesOf(Class<?> clazz) {
        Set<Class<?>> types = new LinkedHashSet<>();

        for (Class<?> type = clazz; type != null && isGroovyScriptDefinedClass(type); type = type.getSuperclass()) {
            types.add(type);
        }

        for (Class<?> type : ClassUtils.getAllInterfacesForClassAsSet(clazz)) {
            if (isGroovyScriptDefinedClass(type)) {
                types.add(type);
            }
        }

        return types;
    }

    private static boolean declaresField(Class<?> type, String name) {
        try {
            type.getDeclaredField(name);
            return true;
        } catch (NoSuchFieldException e) {
            return false;
        }
    }

    private static boolean declaresAccessor(Class<?> type, String propertyName, PropertyAccess access) {
        for (Method method : type.getDeclaredMethods()) {
            if (!method.isSynthetic() && access.isAccessor(method, propertyName)) {
                return true;
            }
        }

        return false;
    }

    private static boolean declaresMethod(Class<?> type, String name, int parameterCount) {
        for (Method method : type.getDeclaredMethods()) {
            if (!method.isSynthetic() && method.getName().equals(name) && method.getParameterCount() == parameterCount) {
                return true;
            }
        }

        return false;
    }

    /**
     * Indicates if the method has been defined in a Groovy script.
     *
     * For example, the following Groovy script declares a method <code>myMethod</code> and will be considered as well:
     * <pre>
     *     def myMethod() {
     *         assert true
     *     }
     *
     *     myMethod()
     * </pre>
     *
     * @param method the method to check.
     * @return <code>true</code> if the method has been declared in a Groovy script, <code>false</code> else.
     */
    private boolean isGroovyScriptDefinedMethod(Method method) {
        return SandboxClassLoader.isScriptClass(method.getDeclaringClass());
    }

    /**
     * Returns all allowed methods for a given class.
     *
     * @param clazz the class.
     * @return the list of all allowed methods for the specified class. If no method is allowed, an empty list will be returned.
     */
    private List<Method> getAllowedMethods(Class<?> clazz) {
        if (methodsByTypeAndSuperTypes.containsKey(clazz)) {
            return methodsByTypeAndSuperTypes.get(clazz);
        }

        List<Method> methods = methodsByType.getOrDefault(clazz, emptyList());

        if (clazz.getSuperclass() != null) {
            methods = Stream.concat(methods.stream(), getAllowedMethods(clazz.getSuperclass()).stream()).collect(Collectors.toList());
        }

        for (Class<?> anInterface : clazz.getInterfaces()) {
            methods = Stream.concat(methods.stream(), getAllowedMethods(anInterface).stream()).collect(Collectors.toList());
        }

        methodsByTypeAndSuperTypes.put(clazz, methods);

        return methods;
    }

    /**
     * Returns all allowed fields for a given class.
     *
     * @param clazz the class.
     * @return the list of all allowed fields for the specified class. If no field is allowed, an empty list will be returned.
     */
    private List<Field> getAllowedFields(Class<?> clazz) {
        return fieldsByType.getOrDefault(clazz, emptyList());
    }

    /**
     * Returns the decision already taken for that key on the receiving class, or takes it and keeps it.
     * <p/>
     * Deliberately a get() followed by a put() rather than a computeIfAbsent(): a decision may re-enter through another
     * check on the same receiving class, hence on this very map, and a nested computeIfAbsent() on a ConcurrentHashMap
     * is rejected as a recursive update.
     */
    private boolean decide(Class<?> receiverClass, Decision key, BooleanSupplier decision) {
        Map<Decision, Boolean> decisions = resolved.get(receiverClass);
        Boolean cachedDecision = decisions.get(key);

        if (cachedDecision != null) {
            return cachedDecision;
        }

        boolean allowed = decision.getAsBoolean();
        decisions.put(key, allowed);

        return allowed;
    }

    private static Object[] prepend(Object first, Object[] others) {
        Object[] all = new Object[others.length + 1];
        all[0] = first;
        System.arraycopy(others, 0, all, 1, others.length);

        return all;
    }

    /**
     * The class a check applies to: a static access carries the class itself, anything else its instance.
     */
    private static Class<?> receiverClass(Object object) {
        return object instanceof Class<?> ? (Class<?>) object : object.getClass();
    }

    /**
     * Transform a given array of objects to an array of corresponding object classes.
     * Note: {@link GString} class will be considered as {@link String} class.
     *
     * @param objects the array of objects.
     * @return the array of corresponding classes.
     */
    private Class<?>[] getClasses(Object[] objects) {
        Class<?>[] argumentClasses = new Class<?>[objects.length];

        for (int i = 0; i < objects.length; i++) {
            if (objects[i] instanceof GString) {
                // Groovy String must be considered as String to resolve methods and handle automatic Groovy cast to String.class.
                argumentClasses[i] = String.class;
            } else {
                argumentClasses[i] = objects[i] != null ? objects[i].getClass() : Object.class;
            }
        }

        return argumentClasses;
    }

    private static void loadWhitelist(Environment environment) {
        List<Method> methods = new ArrayList<>();
        List<Field> fields = new ArrayList<>();
        List<Constructor<?>> constructors = new ArrayList<>();
        List<Class<?>> annotationClasses = new ArrayList<>();
        boolean loadBuiltInWhitelist = true;

        // Load groovy-whitelist from configuration.
        if (environment != null) {
            // Built-in groovy-whitelist will not be loaded if mode is not 'append' (ie: set to 'replace').
            loadBuiltInWhitelist = WHITELIST_MODE.equals(environment.getProperty(WHITELIST_MODE_KEY, WHITELIST_MODE));

            Collection<Object> configWhitelist = EnvironmentUtils.getPropertiesStartingWith(
                (ConfigurableEnvironment) environment,
                WHITELIST_LIST_KEY
            ).values();

            for (Object declaration : configWhitelist) {
                parseDeclaration(String.valueOf(declaration), methods, fields, constructors, annotationClasses);
            }
        }

        // Load built-in groovy-whitelist if required.
        if (loadBuiltInWhitelist) {
            InputStream input = SecuredResolver.class.getResourceAsStream("/groovy-whitelist");
            BufferedReader reader = new BufferedReader(new InputStreamReader(input));

            String declaration;

            try {
                while ((declaration = reader.readLine()) != null) {
                    parseDeclaration(declaration, methods, fields, constructors, annotationClasses);
                }
            } catch (IOException ioe) {
                log.error("Unable to read Groovy built-in groovy-whitelist", ioe);
            }
        }

        methodsByType = methods.stream().collect(Collectors.groupingBy(Method::getDeclaringClass));

        fieldsByType = fields.stream().collect(Collectors.groupingBy(Field::getDeclaringClass));

        constructorsByType = constructors.stream().collect(Collectors.groupingBy(Constructor::getDeclaringClass));

        annotations = new HashSet<>(annotationClasses);
    }

    private static void parseDeclaration(
        String declaration,
        List<Method> methods,
        List<Field> fields,
        List<Constructor<?>> constructors,
        List<Class<?>> annotations
    ) {
        try {
            if (declaration.startsWith(WHITELIST_METHOD_PREFIX)) {
                methods.add(parseMethod(declaration));
            } else if (declaration.startsWith(WHITELIST_FIELD_PREFIX)) {
                fields.add(parseField(declaration));
            } else if (declaration.startsWith(WHITELIST_CONSTRUCTOR_PREFIX)) {
                constructors.add(parseConstructor(declaration));
            } else if (declaration.startsWith(WHITELIST_ANNOTATION_PREFIX)) {
                annotations.add(parseAnnotation(declaration));
            } else if (declaration.startsWith(WHITELIST_CLASS_PREFIX)) {
                methods.addAll(parseAllMethods(declaration));
                fields.addAll(parseAllFields(declaration));
                constructors.addAll(parseAllConstructors(declaration));
            }
        } catch (Exception e) {
            log.warn("The Groovy whitelisted declaration [{}] cannot be loaded. Message is [{}]", declaration, e.toString());
        }
    }

    private static Method parseMethod(String declaration) throws ClassNotFoundException, NoSuchMethodException {
        String[] split = declaration.split(" ");
        String clazzName = split[1];
        String methodName = split[2];
        String[] methodArgs = {};

        if (split.length > 3) {
            methodArgs = Arrays.copyOfRange(split, 3, split.length);
        }

        Class<?>[] argumentClasses = getArgumentClasses(methodArgs);

        Class<?> clazz = ClassUtils.forName(clazzName, SecuredResolver.class.getClassLoader());

        return clazz.getDeclaredMethod(methodName, argumentClasses);
    }

    private static List<Method> parseAllMethods(String declaration) throws ClassNotFoundException {
        String[] split = declaration.split(" ");
        String clazzName = split[1];
        Class<?> clazz = ClassUtils.forName(clazzName, SecuredResolver.class.getClassLoader());

        return Arrays.asList(clazz.getDeclaredMethods());
    }

    private static Field parseField(String declaration) throws ClassNotFoundException, NoSuchFieldException {
        String[] split = declaration.split(" ");
        String clazzName = split[1];
        String fieldName = split[2];
        Class<?> clazz = ClassUtils.forName(clazzName, SecuredResolver.class.getClassLoader());

        return clazz.getDeclaredField(fieldName);
    }

    private static List<Field> parseAllFields(String declaration) throws ClassNotFoundException {
        String[] split = declaration.split(" ");
        String clazzName = split[1];
        Class<?> clazz = ClassUtils.forName(clazzName, SecuredResolver.class.getClassLoader());

        return Arrays.asList(clazz.getDeclaredFields());
    }

    private static Constructor<?> parseConstructor(String declaration) throws ClassNotFoundException, NoSuchMethodException {
        String[] split = declaration.split(" ");
        String clazzName = split[1];
        String[] args = {};

        if (split.length > 2) {
            args = Arrays.copyOfRange(split, 2, split.length);
        }

        Class<?>[] argumentClasses = getArgumentClasses(args);

        Class<?> clazz = ClassUtils.forName(clazzName, SecuredResolver.class.getClassLoader());

        return clazz.getDeclaredConstructor(argumentClasses);
    }

    private static Class<?>[] getArgumentClasses(String[] args) throws ClassNotFoundException {
        Class<?>[] argumentClasses = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            argumentClasses[i] = ClassUtils.forName(args[i], SecuredResolver.class.getClassLoader());
        }
        return argumentClasses;
    }

    private static List<Constructor<?>> parseAllConstructors(String declaration) throws ClassNotFoundException {
        String[] split = declaration.split(" ");
        String clazzName = split[1];
        Class<?> clazz = ClassUtils.forName(clazzName, SecuredResolver.class.getClassLoader());

        return Arrays.asList(clazz.getDeclaredConstructors());
    }

    private static Class<?> parseAnnotation(String declaration) throws ClassNotFoundException {
        String[] split = declaration.split(" ");
        String clazzName = split[1];

        return ClassUtils.forName(clazzName, SecuredResolver.class.getClassLoader());
    }
}
