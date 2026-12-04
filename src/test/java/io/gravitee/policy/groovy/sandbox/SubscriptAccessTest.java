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
import io.gravitee.common.security.jwt.LazyJWT;
import io.gravitee.common.util.URIUtils;
import io.gravitee.gateway.reactive.api.message.DefaultMessage;
import io.gravitee.policy.groovy.model.message.BindableMessageAttributes;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

/**
 * Subscript access in scripts: maps, numeric indexes and classes declaring their own {@code getAt}/{@code putAt} keep
 * their subscript semantics, and a string subscript reads a property exactly like the dotted form.
 */
class SubscriptAccessTest {

    @BeforeEach
    @AfterEach
    void resetWhitelist() {
        SecuredResolver.destroy();
        SecuredResolver.initialize(null);
    }

    private Object evaluate(String script) {
        return evaluate(script, new HashMap<>(Map.of("k", "v")));
    }

    private Object evaluate(String script, Object attrs) {
        Binding binding = new Binding();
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

    static Stream<Map<String, Object>> mapImplementations() {
        return Stream.of(
            new HashMap<>(Map.of("k", "v")),
            new TreeMap<>(Map.of("k", "v")),
            Collections.synchronizedMap(new HashMap<>(Map.of("k", "v"))),
            new BindableMessageAttributes(DefaultMessage.builder().build().attribute("k", "v"))
        );
    }

    @ParameterizedTest
    @MethodSource("mapImplementations")
    void any_map_implementation_is_read_and_written_by_subscript(Map<String, Object> map) {
        assertThat(evaluate("attrs['k']", map)).isEqualTo("v");
        assertThat(evaluate("def n = 'k'; attrs[\"${n}\"]", map)).isEqualTo("v");
        assertThat(evaluate("attrs['absent']", map)).isNull();
        assertThat(evaluate("attrs['k'] = 'w'; attrs['k']", map)).isEqualTo("w");
    }

    @Test
    void unmodifiable_map_is_read_by_subscript() {
        assertThat(evaluate("attrs['k']", Collections.unmodifiableMap(new HashMap<>(Map.of("k", "v"))))).isEqualTo("v");
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "method java.util.Map get java.lang.Object,method java.util.Map put java.lang.Object java.lang.Object",
            "method org.codehaus.groovy.runtime.DefaultGroovyMethods getAt java.util.Map java.lang.Object," +
                "method org.codehaus.groovy.runtime.DefaultGroovyMethods putAt java.util.Map java.lang.Object java.lang.Object",
        }
    )
    void map_subscript_works_with_a_custom_whitelist(String declarations) {
        replaceWhitelist(declarations.split(","));

        assertThat(evaluate("attrs['k'] = 'w'; attrs['k']")).isEqualTo("w");
    }

    @ParameterizedTest
    @ValueSource(strings = { "attrs['k']", "attrs['k'] = 'w'" })
    void map_subscript_is_refused_when_a_custom_whitelist_allows_no_map_access(String script) {
        replaceWhitelist("method java.lang.String length");

        assertThatThrownBy(() -> evaluate(script)).isInstanceOf(SecurityException.class);
    }

    private static void replaceWhitelist(String... declarations) {
        Map<String, Object> properties = new HashMap<>(Map.of("groovy.whitelist.mode", "replace"));
        for (int i = 0; i < declarations.length; i++) {
            properties.put("groovy.whitelist.list[" + i + "]", declarations[i]);
        }
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("whitelist", properties));
        SecuredResolver.destroy();
        SecuredResolver.initialize(environment);
    }

    @Test
    void query_parameters_are_read_and_written_by_subscript() {
        assertThat(evaluate("attrs['q'][0]", URIUtils.parameters("/test?q=hello"))).isEqualTo("hello");
        assertThat(evaluate("attrs['q'] = 'bye'; attrs['q']", URIUtils.parameters("/test?q=hello"))).isEqualTo(List.of("bye"));
        assertThat(evaluate("attrs['q'] = ['a', 'b']; attrs['q']", URIUtils.parameters("/test?q=hello"))).isEqualTo(
            evaluate("attrs.q = ['a', 'b']; attrs.q", URIUtils.parameters("/test?q=hello"))
        );
    }

    @ParameterizedTest
    @ValueSource(strings = { "attrs['jwt']['claims']['sub']", "attrs.jwt.claims.sub", "attrs['jwt'].getClaims().get('sub')" })
    void jwt_claims_are_readable(String script) {
        // Unsigned token whose subject is alice.
        LazyJWT jwt = new LazyJWT("eyJhbGciOiJub25lIn0.eyJzdWIiOiJhbGljZSJ9.");

        assertThat(evaluate(script, Map.of("jwt", jwt))).isEqualTo("alice");
        assertThat(evaluate("attrs['jwt']['headers']['alg']", Map.of("jwt", jwt))).isEqualTo("none");
        assertThat(evaluate("attrs['jwt']['token']", Map.of("jwt", jwt))).isEqualTo(jwt.getToken());
    }

    @Test
    void parsed_xml_is_read_by_subscript() {
        String xml = "def xml = new groovy.util.XmlSlurper().parseText('<order id=\"7\"><item>book</item></order>'); ";

        assertThat(evaluate(xml + "xml['item'].toString()")).isEqualTo("book");
        assertThat(evaluate(xml + "xml['@id'].toString()")).isEqualTo("7");
        // A name always selects nodes, even when it is also a Java property: no such element, so no text.
        assertThat(evaluate(xml + "xml['body']")).hasToString("");
    }
}
