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

import org.kohsuke.groovy.sandbox.impl.Checker;

/**
 * Entry points of the casts of a sandboxed script, explicit ({@code (T) x}, {@code x as T}) or implicit (a value
 * converted to the declared type of its destination). They add the checks the sandbox needs on top of the ones
 * {@link Checker} runs.
 */
public final class SandboxCasts {

    private SandboxCasts() {}

    public static Object checkedCast(Class<?> clazz, Object exp, boolean ignoreAutoboxing, boolean coerce, boolean strict)
        throws Throwable {
        if (coerce) {
            // Only a coercion ('as') is concerned: a plain cast to an interface the value does not implement fails.
            SecuredInterceptor.guardInterfaceCoercion(exp, clazz);
        }

        // Checker does not follow a map converted to a script class into the property writes it causes.
        ImplicitCasts.check(clazz, exp);

        return Checker.checkedCast(clazz, exp, ignoreAutoboxing, coerce, strict);
    }

    /**
     * Inserted by the sandbox transformer wherever Groovy converts a value to a declared type on its own (typed
     * returns, field initialisers, parameter defaults, assignments to typed variables and fields). Only checks: the
     * value is returned unchanged and Groovy converts it as usual.
     */
    public static Object checkedImplicitCast(Class<?> clazz, Object value) {
        ImplicitCasts.check(clazz, value);

        return value;
    }
}
