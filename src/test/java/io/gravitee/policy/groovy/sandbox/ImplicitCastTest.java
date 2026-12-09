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
 * Groovy converts a value to the declared type of its destination, and converting a list or a map to a class calls
 * one of its constructors. Every such implicit conversion must be authorised like an explicit {@code new}.
 * {@link java.io.File} stands for any non-whitelisted class.
 */
class ImplicitCastTest {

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
            // local variables
            "java.io.File f = ['/tmp/x']; f",
            "java.io.File f; f = ['/tmp/x']; f",
            // assignment operators converting to the declared type
            "java.io.File f = null; f ?= ['/tmp/x']; f",
            "class A { java.io.File f; def m() { f ?= ['/tmp/x'] } }; new A().m()",
            "class A { java.io.File f; def m() { this.f ?= ['/tmp/x'] } }; new A().m()",
            "class A { static java.io.File f; static m() { f ?= ['/tmp/x'] } }; A.m()",
            "java.io.File f = [path: '/tmp/x']; f",
            // explicit cast, already covered
            "(java.io.File) ['/tmp/x']",
            // typed returns
            "java.io.File m() { ['/tmp/x'] }; m()",
            "class A { java.io.File m() { ['/tmp/x'] } }; new A().m()",
            // parameter defaults
            "def m(java.io.File f = ['/tmp/x']) { f }; m()",
            // fields and properties of script classes
            "class A { java.io.File f = ['/tmp/x'] }; new A().f",
            "class A { java.io.File f }; def a = new A(); a.f = ['/tmp/x']; a.f",
            "class A { java.io.File f }; def a = new A(); a['f'] = ['/tmp/x']; a.f",
            "class A { java.io.File f }; def a = new A(); a.@f = ['/tmp/x']; a.f",
            "class A { java.io.File f }; new A(f: ['/tmp/x']).f",
            "class A { java.io.File f }; new A([f: ['/tmp/x']]).f",
            "class A { java.io.File f; void put(v) { f = v } }; def a = new A(); a.put(['/tmp/x']); a.f",
            "class A { java.io.File f; void put(v) { this.f = v } }; def a = new A(); a.put(['/tmp/x']); a.f",
            "class A { java.io.File f; A(v) { f = v } }; new A(['/tmp/x']).f",
            "class A { java.io.File f; A(v) { this.f = v } }; new A(['/tmp/x']).f",
            "class A { static java.io.File f }; A.f = ['/tmp/x']; A.f",
            "class A { private java.io.File f; def get() { f } }; def a = new A(); a.f = ['/tmp/x']; a.get()",
            // a map converted to a script class writes each entry as a property
            "class A { java.io.File f }; A a = [f: ['/tmp/x']]; a.f",
            "class A { java.io.File f }; ((A) [f: ['/tmp/x']]).f",
            "class A { java.io.File f }; ([f: ['/tmp/x']] as A).f",
            "class A { java.io.File f }; [f: ['/tmp/x']].asType(A).f",
            "class A { java.io.File f }; A m() { [f: ['/tmp/x']] }; m().f",
            // arrays convert each element
            "class A { java.io.File[] fs }; def a = new A(); a.fs = [['/tmp/x']]; a.fs",
            "java.io.File[] fs = [['/tmp/x']]; fs",
            "[['/tmp/x']].asType(java.io.File[])",
            "[['/tmp/x']] as java.io.File[]",
            "class A { java.io.File f }; def a = new A(); a.f = ['/tmp/x'] as Object[]; a.f",
            // other ways to reach a property write
            "class A { java.io.File f }; def a = new A(); a.with { f = ['/tmp/x'] }; a.f",
            "class A { java.io.File f }; def a = new A(); a.with { delegate.f = ['/tmp/x'] }; a.f",
            "class A { java.io.File f }; def a = new A(); [a]*.f = ['/tmp/x']; a.f",
            "class B { java.io.File f }; class A { B b = new B() }; def a = new A(); a.b.f = ['/tmp/x']; a.b.f",
            "class A { java.io.File f; def leftShift(v) { f = v } }; def a = new A(); a << ['/tmp/x']; a.f",
            // for-each
            "for (java.io.File f in [['/tmp/x']]) { return f }",
        }
    )
    void implicitCastCannotReachANonWhitelistedConstructor(String script) {
        assertThatThrownBy(() -> evaluate(script))
            .isInstanceOf(SecurityException.class)
            .hasMessageContaining("java.io.File");
    }

    /**
     * Groovy does not convert a list to the type of a parameter: these calls do not resolve, so nothing is built.
     */
    @ParameterizedTest
    @ValueSource(
        strings = {
            "class A { java.io.File f }; def a = new A(); a.setF(['/tmp/x']); a.f",
            "class A { java.io.File f }; def a = new A(); a.setProperty('f', ['/tmp/x']); a.f",
            "def m(java.io.File f) { f }; m(['/tmp/x'])",
            "class A { def m(java.io.File f) { f } }; new A().m(['/tmp/x'])",
            "class A { A(java.io.File f) {} }; new A(['/tmp/x'])",
            "{ java.io.File f -> f }.call(['/tmp/x'])",
        }
    )
    void callsWithAnUnconvertedArgumentDoNotResolve(String script) {
        assertThatThrownBy(() -> evaluate(script))
            .isInstanceOf(SecurityException.class)
            .hasMessageMatching("(Failed to resolve method|Unable to find constructor).*");
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "def s = 'abc'; s >>= 1; s",
            "String s = 'abc'; s >>= 1; s",
            "class A { def f = 'abc'; def m() { f >>= 1 } }; new A().m()",
            "class A { def f = 'abc'; def m() { this.f >>= 1 } }; new A().m()",
            "class A { static f = 'abc'; static m() { f >>= 1 } }; A.m()",
        }
    )
    void compoundAssignmentRunsACheckedOperator(String script) {
        assertThatThrownBy(() -> evaluate(script))
            .isInstanceOf(SecurityException.class)
            .hasMessageContaining("rightShift");
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '¤',
        quoteCharacter = '\u0000',
        value = {
            "class A { String s; int n; List l; Map m }; def a = new A(s: 'x', n: 1, l: [1], m: [a: 1]); [a.s, a.n, a.l, a.m] \u00a4 [x, 1, [1], {a=1}]",
            "class P { String name }; P p = [name: 'x']; p.name \u00a4 x",
            "class P { String name }; P m() { new P(name: 'y') }; m().name \u00a4 y",
            "class P { String name }; P m() { [name: 'w'] }; m().name \u00a4 w",
            "List<String> m() { ['a'] }; m() \u00a4 [a]",
            "Set s = [1, 1]; s \u00a4 [1]",
            "String[] arr = ['a', 'b']; arr.length \u00a4 2",
            "int[] arr = [1, 2]; arr.sum() \u00a4 3",
            "Map<String, Object> m = [:]; m.a = 1; m \u00a4 {a=1}",
            "BigDecimal b = 1; b \u00a4 1",
            "class A { List<String> items = []; def add(v) { items << v; this } }; new A().add('x').items \u00a4 [x]",
            "{ String s = 'x' -> s }() \u00a4 x",
            "def m(List l = [1]) { l }; m() \u00a4 [1]",
            "List m() { [1, 2].collect { [it] } }; m() \u00a4 [[1], [2]]",
            "class A { java.io.File m() { null } }; new A().m() \u00a4 null",
            "def json = new groovy.json.JsonSlurper().parseText('{\"a\":1}'); Map m = json; m.a \u00a4 1",
            "class P { String name; int age }; List<P> ps = [[name: 'a', age: 1]].collect { it as P }; ps[0].name \u00a4 a",
            "class P { String name }; P p = new P(); p.name = 'z'; p.name \u00a4 z",
            "Boolean b = 'true'; b \u00a4 true",
            "class P { String name; P(String n) { name = n } }; P p = ['q']; p.name \u00a4 q",
            "class P { String name; P(String n) { this.name = n } }; new P('r').name \u00a4 r",
            "class A { Set tags = ['a', 'a'] }; new A().tags \u00a4 [a]",
            "class A { static int count = 0; static inc() { count = count + 1 } }; A.inc(); A.count \u00a4 1",
            "Integer m() { '5'.toInteger() }; m() \u00a4 5",
            "Iterable m() { [1] }; m() \u00a4 [1]",
            "Collection c; c = [1, 2] as Set; c \u00a4 [1, 2]",
            "Object[] arr = [1, 2]; arr.length \u00a4 2",
            "class A { List<A> children = []; String n }; def a = new A(n: 'p', children: [new A(n: 'c')]); a.children[0].n \u00a4 c",
            "int i = 1; i += 2; i *= 3; i -= 1; i \u00a4 8",
            "String s = 'a'; s += 'b'; s ?= 'c'; s \u00a4 ab",
            "def l = [1]; l += [2]; l <<= 3; l \u00a4 [1, 2, 3]",
            "Integer n = null; n ?= 4; n \u00a4 4",
            "class A { int c = 0; List l = []; def m() { c += 2; this.c += 1; this.l += [2]; [c, l] } }; new A().m() \u00a4 [3, [2]]",
            "class A { static int c = 1; static m() { c += 1; c } }; A.m() \u00a4 2",
            "[[1], [2]].asType(Integer[][]).length \u00a4 2",
        }
    )
    void legitimateConversionsArePreserved(String script, String expected) {
        assertThat(String.valueOf(evaluate(script))).isEqualTo(expected);
    }
}
