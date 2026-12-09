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

import groovy.lang.GroovyClassLoader;
import org.codehaus.groovy.control.CompilerConfiguration;

/**
 * The class loader compiling the sandboxed scripts. Its exact type marks the classes the sandbox trusts as written by a
 * script: every class of a compiled script is defined by a {@link GroovyClassLoader.InnerLoader} whose parent is an
 * instance of this class. Classes defined by any other loader are not script classes.
 */
final class SandboxClassLoader extends GroovyClassLoader {

    SandboxClassLoader(ClassLoader parent, CompilerConfiguration configuration) {
        super(parent, configuration);
    }

    /**
     * Whether the given class was compiled from a sandboxed script.
     */
    static boolean isScriptClass(Class<?> clazz) {
        ClassLoader loader = clazz.getClassLoader();

        if (loader == null) {
            return false;
        }

        if (loader.getClass() == SandboxClassLoader.class) {
            return true;
        }

        return loader.getClass() == GroovyClassLoader.InnerLoader.class && loader.getParent() instanceof SandboxClassLoader;
    }
}
