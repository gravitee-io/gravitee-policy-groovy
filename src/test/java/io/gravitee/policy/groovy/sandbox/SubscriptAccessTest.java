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

import groovy.lang.Binding;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Subscript access in scripts: maps, numeric indexes and classes declaring their own {@code getAt}/{@code putAt} keep
 * their subscript semantics, and a string subscript reads a property exactly like the dotted form.
 */
class SubscriptAccessTest {

    @BeforeEach
    void setUp() {
        SecuredResolver.destroy();
        SecuredResolver.initialize(null);
    }

    private Object evaluate(String script) {
        Binding binding = new Binding();
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("k", "v");
        binding.setVariable("attrs", attrs);
        return new SecuredGroovyShell().evaluate(script, binding);
    }

    @Test
    void map_read_and_write_by_subscript_keep_working() {
        assertThat(evaluate("def m = [a: 1]; m['b'] = 2; m['a'] + m['b']")).isEqualTo(3);
        assertThat(evaluate("def m = [:]; def k = 'x'; m[\"${k}\"] = 1; m.putAt('y', 2); m.getAt('x') + m['y']")).isEqualTo(3);
    }

    @Test
    void parsed_json_by_subscript_keeps_working() {
        assertThat(evaluate("new groovy.json.JsonSlurper().parseText('{\"a\":{\"b\":\"c\"}}')['a']['b']")).isEqualTo("c");
    }

    @Test
    void list_of_maps_by_subscript_keeps_working() {
        assertThat(evaluate("[[n: 'x'], [n: 'y']]['n']")).isEqualTo(List.of("x", "y"));
        assertThat(evaluate("[[n: 'x'], null, [n: 'y']].getAt('n')")).isEqualTo(List.of("x", "y"));
    }

    @Test
    void nested_list_of_maps_by_subscript_keeps_working() {
        assertThat(evaluate("[[[n: 'x']], [[n: 'y']]]['n']")).isEqualTo(List.of(List.of("x"), List.of("y")));
    }

    @Test
    void index_access_keeps_working() {
        assertThat(evaluate("[1, 2, 3][1]")).isEqualTo(2);
        assertThat(evaluate("'a b c'.split(' ')[2]")).isEqualTo("c");
        assertThat(evaluate("'abc'[0]")).isEqualTo("a");
        assertThat(evaluate("def l = [1, 2]; l[0] = 5; l")).isEqualTo(List.of(5, 2));
    }

    @Test
    void map_in_binding_by_subscript_keeps_working() {
        assertThat(evaluate("attrs['k']")).isEqualTo("v");
        assertThat(evaluate("attrs['n'] = 'w'; attrs['n']")).isEqualTo("w");
    }

    @ParameterizedTest
    @ValueSource(strings = { "'abc'['empty']", "'abc'.getAt('empty')" })
    void allowed_property_by_subscript_matches_the_dotted_form(String script) {
        assertThat(evaluate(script)).isEqualTo(evaluate("'abc'.empty"));
    }

    @Test
    void script_defined_class_by_subscript_matches_the_dotted_form() {
        assertThat(evaluate("class Foo { def x = 1 }; def f = new Foo(); f['x'] = 2; [f['x'], f.x]")).isEqualTo(List.of(2, 2));
    }

    @Test
    void script_defined_class_with_its_own_getAt_keeps_its_semantics() {
        assertThat(evaluate("class Bag { def getAt(String k) { k.toUpperCase() } }; new Bag()['abc']")).isEqualTo("ABC");
        assertThat(evaluate("class Bag { def getAt(String k) { k.toUpperCase() } }; def p = 'b'; new Bag()[\"a${p}c\"]")).isEqualTo("ABC");
        assertThat(
            evaluate("class Box { def v; void putAt(String k, Object x) { v = k + x } }; def b = new Box(); b['k'] = 1; b.v")
        ).isEqualTo("k1");
    }

    @Test
    void script_binding_variable_by_subscript_matches_the_dotted_form() {
        assertThat(evaluate("v = 3; this['v']")).isEqualTo(3);
    }
}
