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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import groovy.lang.Binding;
import groovy.lang.GroovyClassLoader;
import groovy.util.ProxyGenerator;
import java.io.File;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pins which classes the sandbox trusts as written by the script, and which interface coercions a script may perform.
 * Uses benign targets only.
 */
class SandboxCoercionTest {

    @BeforeEach
    void setUp() {
        SecuredResolver.destroy();
        SecuredResolver.initialize(null);
    }

    private Object evaluate(String script) {
        return evaluate(script, new Binding());
    }

    private Object evaluate(String script, Binding binding) {
        return new SecuredGroovyShell().evaluate(script, binding);
    }

    // --- only classes compiled from the script are script classes ---

    @Test
    void classesDefinedByAnotherGroovyLoaderFollowTheWhitelist() {
        Object wrapper = ProxyGenerator.INSTANCE.instantiateDelegate(List.of(Cloneable.class), new File("/tmp/x"));
        assertThat(wrapper.getClass().getClassLoader()).isInstanceOf(GroovyClassLoader.class);

        Binding binding = new Binding();
        binding.setVariable("wrapper", wrapper);

        assertThatThrownBy(() -> evaluate("wrapper.exists()", binding)).isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> evaluate("wrapper.path", binding)).isInstanceOf(SecurityException.class);
    }

    @Test
    void withTraitsIsNotAllowed() {
        assertThatThrownBy(() -> evaluate("'x'.withTraits(Cloneable)")).isInstanceOf(SecurityException.class);
    }

    // --- coercion to an interface the value does not implement ---

    @Test
    void asOperatorOnlyCoercesSupportedValuesToAnInterface() {
        assertThatThrownBy(() -> evaluate("'x' as Runnable")).isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> evaluate("'x' as Cloneable")).isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> evaluate("5 as Cloneable")).isInstanceOf(SecurityException.class);
    }

    @Test
    void asTypeOnlyCoercesSupportedValuesToAnInterface() {
        assertThatThrownBy(() -> evaluate("'x'.asType(Runnable)")).isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> evaluate("'x'.asType(Cloneable)")).isInstanceOf(SecurityException.class);
    }

    // --- legitimate uses are preserved ---

    @Test
    void closureCoercionsArePreserved() {
        assertThat((Object) evaluate("def r = { -> 'ok' } as java.util.concurrent.Callable; r.call()")).isEqualTo("ok");
    }

    @Test
    void standardCollectionCoercionsArePreserved() {
        assertThat((Object) evaluate("'abc' as List")).isEqualTo(List.of("a", "b", "c"));
        assertThat((Object) evaluate("[1, 1, 2] as Set")).isEqualTo(java.util.Set.of(1, 2));
        assertThat((Object) evaluate("[a: 1] as Map")).isEqualTo(Map.of("a", 1));
    }

    @Test
    void coercionToAnAlreadyImplementedInterfaceIsPreserved() {
        assertThat((Object) evaluate("'x' as CharSequence")).isEqualTo("x");
        assertThat((Object) evaluate("1 as Comparable")).isEqualTo(1);
    }

    @Test
    void scriptClassesKeepWorking() {
        String script = """
            interface Greeter { String greet(String name) }
            class Polite implements Greeter {
                String prefix = 'Hello'
                String greet(String name) { "${prefix} ${name}" }
            }
            class Shouter { String greet(Object name) { name.toUpperCase() } }
            def p = new Polite()
            p.prefix = 'Hi'
            def s = new Shouter() as Greeter
            [p.greet('bob'), s.greet('bob'), { n -> n.reverse() }.call('bob')]
            """;

        assertThat((Object) evaluate(script)).isEqualTo(List.of("Hi bob", "BOB", "bob"));
    }
}
