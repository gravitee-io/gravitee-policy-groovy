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
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

/**
 * A class written by the script is trusted for the members it declares, not for the ones it inherits: those follow the
 * whitelist, as they would on the superclass itself.
 */
class ScriptSubclassMemberTest {

    private static final String BASE = "io.gravitee.policy.groovy.sandbox.NonWhitelistedBase";

    private static final String DTD_ACCESS = "'http://javax.xml.XMLConstants/property/accessExternalDTD'";

    @BeforeEach
    void setUp() {
        // Only the constructor is whitelisted, so that instances exist and their inherited members can be tried.
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("whitelist", Map.of("groovy.whitelist.list[0]", "new " + BASE)));
        SecuredResolver.destroy();
        SecuredResolver.initialize(environment);
        NonWhitelistedBase.reset();
    }

    @AfterEach
    void tearDown() {
        NonWhitelistedBase.reset();
    }

    private Object evaluate(String script) {
        return new SecuredGroovyShell().evaluate(script, new Binding());
    }

    @Test
    void decisionsAreNotSharedBetweenSameNamedClassesOfTwoScripts() {
        assertThat(evaluate("class S { static String staticSecret = 'own' }; S.staticSecret")).isEqualTo("own");
        assertThatThrownBy(() -> evaluate("class S extends " + BASE + " {}; S.staticSecret"))
            .isInstanceOf(SecurityException.class)
            .hasMessageContaining("staticSecret");
    }

    @Test
    void aScriptSubclassCanBeInstantiated() {
        assertThat(evaluate("class S extends " + BASE + " {}; new S()")).isInstanceOf(NonWhitelistedBase.class);
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '¤',
        quoteCharacter = '\u0000',
        value = {
            // static members, reachable without any instance
            "class S extends " + BASE + " {}; S.staticSecret \u00a4 staticSecret",
            "class S extends " + BASE + " {}; S.staticSecret = 'changed' \u00a4 staticSecret",
            "class S extends " + BASE + " {}; S.staticValue \u00a4 staticValue",
            "class S extends " + BASE + " {}; S.staticValue = 'changed' \u00a4 staticValue",
            "class S extends " + BASE + " {}; S.@staticValue \u00a4 staticValue",
            "class S extends " + BASE + " {}; S.@staticValue = 'changed' \u00a4 staticValue",
            "class S extends " + BASE + " {}; S['staticSecret'] \u00a4 staticSecret",
            // inherited instance members
            "class S extends " + BASE + " {}; new S().secret \u00a4 secret",
            "class S extends " + BASE + " {}; new S().secret = 'changed' \u00a4 secret",
            "class S extends " + BASE + " {}; new S().instanceValue \u00a4 instanceValue",
            "class S extends " + BASE + " {}; new S().@instanceValue \u00a4 instanceValue",
            "class S extends groovy.util.XmlSlurper {}; new S().document \u00a4 document",
            "class S extends groovy.util.XmlSlurper {}; new S().errorHandler = null \u00a4 errorHandler",
            // a Java class handling every property of the object itself
            "class S extends groovy.util.XmlSlurper { groovy.util.slurpersupport.GPathResult getDocument() { null } }; new S().document \u00a4 document",
            "class S extends groovy.util.XmlSlurper { def propertyMissing(String n) { n } }; new S().anything \u00a4 anything",
            "class S extends groovy.util.XmlSlurper { def propertyMissing(String n, v) {} }; new S().anything = 'x' \u00a4 anything",
            "class S extends groovy.util.XmlSlurper { def propertyMissing(String n) { n }; def m() { this.anything } }; new S().m() \u00a4 anything",
            "class S extends groovy.util.XmlSlurper { def propertyMissing(String n) { n }; def m() { super.anything } }; new S().m() \u00a4 anything",
            "class S extends groovy.util.XmlSlurper { def propertyMissing(String n) { n } }; new S()['anything'] \u00a4 anything",
            // a script member does not cover an inherited Java one, of the other direction or of the same name
            "class S extends " + BASE + " { def setStaticSecret(v) {} }; S.staticSecret \u00a4 staticSecret",
            "class S extends " + BASE + " { static String getStaticSecret() { 'm' } }; S.staticSecret = 'changed' \u00a4 staticSecret",
            "class S extends " + BASE + " { def setSecret(v) {} }; new S().secret \u00a4 secret",
            "class S extends " + BASE + " { String getSecret() { 'm' } }; new S().secret = 'changed' \u00a4 secret",
            "class S extends " + BASE + " { def propertyMissing(String n) { n } }; S.staticSecret \u00a4 staticSecret",
            "class S extends " + BASE + " { def propertyMissing(String n, v) {} }; S.staticValue = 'changed' \u00a4 staticValue",
            "class S extends " + BASE + " { def propertyMissing(String n) { n } }; new S().instanceValue \u00a4 instanceValue",
            "class S extends " + BASE + " { static String getStaticValue() { 'm' } }; S.@staticValue = 'changed' \u00a4 staticValue",
            // a decision taken for a static access or a conversion is not reused for an instance
            "class S extends groovy.util.XmlSlurper { def propertyMissing(String n, v) {} }; try { S." +
                DTD_ACCESS +
                " = 'all' } catch (MissingPropertyException e) {}; new S()." +
                DTD_ACCESS +
                " = 'all' \u00a4 accessExternalDTD",
            "class S extends groovy.util.XmlSlurper { def propertyMissing(String n, v) {} }; try { S t = [(" +
                DTD_ACCESS +
                "): 'all'] } catch (e) {}; new S()." +
                DTD_ACCESS +
                " = 'all' \u00a4 accessExternalDTD",
            "class S extends groovy.util.XmlSlurper { def propertyMissing(String n, v) {} }; S t = [(" +
                DTD_ACCESS +
                "): 'all'] \u00a4 accessExternalDTD",
            // through an intermediate script class
            "class A extends " + BASE + " {}; class B extends A { String own }; B.staticSecret \u00a4 staticSecret",
        }
    )
    void inheritedNonWhitelistedMembersAreRefused(String script, String member) {
        assertThatThrownBy(() -> evaluate(script))
            .isInstanceOf(SecurityException.class)
            .hasMessageContaining(member);
        assertThat(NonWhitelistedBase.hidden()).isEqualTo("hidden");
        assertThat(NonWhitelistedBase.staticValue).isEqualTo("static");
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '¤',
        quoteCharacter = '\u0000',
        value = {
            "class A { String n = 'a' }; new A().n ¤ a",
            "class A { String n }; def a = new A(); a.n = 'b'; a.n ¤ b",
            "class A { String n }; def a = new A(); a['n'] = 'c'; a['n'] ¤ c",
            "class A { private String n = 'd' }; new A().@n ¤ d",
            "class A { static int count = 2 }; A.count ¤ 2",
            "class A { static int count = 2 }; A.count = 3; A.count ¤ 3",
            "class A { String getComputed() { 'e' } }; new A().computed ¤ e",
            "class A { boolean isOk() { true } }; new A().ok ¤ true",
            "class A { def store = [:]; void setX(v) { store.x = v } }; def a = new A(); a.x = 'f'; a.store.x ¤ f",
            "class A { def propertyMissing(String n) { n.toUpperCase() } }; new A().foo ¤ FOO",
            "class A { String n = 'g' }; class B extends A {}; new B().n ¤ g",
            "class A { String n = 'h' }; class B extends A { String m = 'i' }; def b = new B(); b.n + b.m ¤ hi",
            "class S extends groovy.json.JsonSlurper { String tag = 'j' }; new S().tag ¤ j",
            "class S extends groovy.json.JsonSlurper {}; new S().maxSizeForInMemory > 0 ¤ true",
            "interface I { String C = 'k' }; class A implements I {}; new A().C + A.C ¤ kk",
            "def c = { -> 1 }; c.delegate == this ¤ true",
            "x = 1; [1, 2].each { x = x + it }; x ¤ 4",
        }
    )
    void membersDeclaredByScriptClassesKeepWorking(String script, String expected) {
        assertThat(String.valueOf(evaluate(script))).isEqualTo(expected);
    }
}
