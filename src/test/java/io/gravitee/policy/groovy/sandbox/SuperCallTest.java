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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * A {@code super.m()} call runs the method of the superclass, so that is the method to authorise, not the override a
 * script class declares.
 */
class SuperCallTest {

    @BeforeEach
    void setUp() {
        SecuredResolver.destroy();
        SecuredResolver.initialize(null);
    }

    private Object evaluate(String script) {
        return new SecuredGroovyShell().evaluate(script, new Binding());
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            // an override declared by the script does not make the superclass method allowed
            "class S extends groovy.util.XmlSlurper { groovy.util.slurpersupport.GPathResult getDocument() { super.getDocument() } }; new S().getDocument()",
            "class S implements Cloneable { Object clone() { super.clone() } }; new S().clone()",
            // nor does an intermediate script class
            "class A extends groovy.util.XmlSlurper {}; class B extends A { groovy.util.slurpersupport.GPathResult getDocument() { super.getDocument() } }; new B().getDocument()",
            // a superclass method under another name
            "class S extends groovy.util.XmlSlurper { def m() { super.getDocument() } }; new S().m()",
        }
    )
    void superCallToANonWhitelistedMethodIsRefused(String script) {
        assertThatThrownBy(() -> evaluate(script)).isInstanceOf(SecurityException.class);
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '¤',
        quoteCharacter = '\u0000',
        value = {
            "class A { def m() { 'a' } }; class B extends A { def m() { super.m() + 'b' } }; new B().m() ¤ ab",
            "class A { protected def m() { 'a' } }; class B extends A { def m() { super.m() + 'b' } }; new B().m() ¤ ab",
            "class A { String n = 'a'; def m(x) { n + x } }; class B extends A { def m(x) { super.m(x) + 'b' } }; new B().m(1) ¤ a1b",
            "class A { def m() { 'a' } }; class B extends A {}; class C extends B { def m() { super.m() + 'c' } }; new C().m() ¤ ac",
            "class S extends groovy.util.XmlSlurper { groovy.util.slurpersupport.GPathResult parseText(String t) { super.parseText(t) } }; new S().parseText('<a>b</a>').toString() ¤ b",
            "class S extends groovy.json.JsonSlurper { int m() { super.getMaxSizeForInMemory() } }; new S().m() > 0 ¤ true",
            "class S { String toString() { 'S:' + super.toString().startsWith('S') } }; new S().toString() ¤ S:true",
        }
    )
    void superCallToAnAllowedMethodKeepsWorking(String script, String expected) {
        assertThat(String.valueOf(evaluate(script))).isEqualTo(expected);
    }
}
