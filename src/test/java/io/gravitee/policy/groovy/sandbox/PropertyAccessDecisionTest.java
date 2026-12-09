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
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Reading and writing a property are separate decisions, whatever the order in which a script performs them.
 */
class PropertyAccessDecisionTest {

    @BeforeEach
    void setUp() {
        SecuredResolver.destroy();
        SecuredResolver.initialize(null);
    }

    @Test
    void aReadablePropertyIsNotWritableUnlessItsSetterIsAllowed() {
        Map<String, Object> map = new HashMap<>(Map.of("a", 1));
        Binding binding = new Binding();
        binding.setVariable("entry", map.entrySet().iterator().next());
        SecuredGroovyShell shell = new SecuredGroovyShell();

        assertThat((Object) shell.evaluate("entry.value", binding)).isEqualTo(1);
        assertThatThrownBy(() -> shell.evaluate("entry.value = 2", binding)).isInstanceOf(SecurityException.class);
        assertThat(map).containsEntry("a", 1);
    }

    @Test
    void aWritablePropertyIsNotReadableUnlessItsGetterIsAllowed() {
        SecuredResolver resolver = SecuredResolver.getInstance();
        Map.Entry<String, Object> entry = new HashMap<>(Map.<String, Object>of("a", 1)).entrySet().iterator().next();

        assertThat(resolver.isSetPropertyAllowed(entry, "value", 2)).isFalse();
        assertThat(resolver.isGetPropertyAllowed(entry, "value")).isTrue();
        assertThat(resolver.isSetPropertyAllowed(entry, "value", 2)).isFalse();
    }
}
