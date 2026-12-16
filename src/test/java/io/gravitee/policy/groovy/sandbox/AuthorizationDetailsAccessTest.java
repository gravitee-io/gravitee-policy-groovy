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
import io.gravitee.am.model.oauth2.AuthorizationDetails;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Scripts read the RFC 9396 authorization details that Access Management exposes to policies.
 */
class AuthorizationDetailsAccessTest {

    private static final AuthorizationDetails DETAILS = AuthorizationDetails.of(
        List.of(
            Map.of("type", "payment_initiation", "instructedAmount", Map.of("currency", "GBP", "amount", "250.00")),
            Map.of("type", "account_information", "actions", List.of("list_accounts"))
        )
    );

    @BeforeEach
    @AfterEach
    void resetWhitelist() {
        SecuredResolver.destroy();
        SecuredResolver.initialize(null);
    }

    private Object evaluate(String script) {
        Binding binding = new Binding();
        binding.setVariable("details", DETAILS);
        return new SecuredGroovyShell().evaluate(script, binding);
    }

    @Test
    void should_read_the_types() {
        assertThat(evaluate("details.types.contains('payment_initiation')")).isEqualTo(true);
    }

    @Test
    void should_read_an_element_by_type() {
        assertThat(evaluate("new BigDecimal(details.byType['payment_initiation'][0].instructedAmount.amount) > 100")).isEqualTo(true);
        assertThat(evaluate("details.byType['payment_initiation'][0]['instructedAmount']['currency']")).isEqualTo("GBP");
    }

    @Test
    void should_read_every_element() {
        assertThat(evaluate("details.all.collect { it.type }")).isEqualTo(List.of("payment_initiation", "account_information"));
        assertThat(evaluate("details.all.any { it.type == 'account_information' && it.actions.contains('list_accounts') }")).isEqualTo(
            true
        );
    }

    @Test
    void should_read_the_raw_elements() {
        assertThat(evaluate("details.raw.collect { it.type }")).isEqualTo(List.of("payment_initiation", "account_information"));
        assertThat(evaluate("details.empty")).isEqualTo(false);
    }
}
