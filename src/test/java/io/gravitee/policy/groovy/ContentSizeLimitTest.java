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
package io.gravitee.policy.groovy;

import static io.gravitee.policy.groovy.ContentSizeLimitTestSupport.maxSize;
import static io.gravitee.policy.groovy.ContentSizeLimitTestSupport.resetMaxSize;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.gravitee.policy.api.PolicyContextProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.env.Environment;
import org.springframework.mock.env.MockEnvironment;

/**
 * @author GraviteeSource Team
 */
class ContentSizeLimitTest {

    @AfterEach
    void reset() {
        resetMaxSize();
    }

    @Test
    void should_read_max_size_from_configuration() {
        maxSize("1024");

        assertThat(ContentSizeLimit.maxSize()).isEqualTo(1024L);
    }

    @ParameterizedTest
    @CsvSource({ "10MB, 10485760", "512KB, 524288", "1GB, 1073741824", "2048B, 2048", "10 MB, 10485760", "' 1024 ', 1024" })
    void should_read_max_size_with_a_unit(String value, long expected) {
        maxSize(value);

        assertThat(ContentSizeLimit.maxSize()).isEqualTo(expected);
    }

    @Test
    void should_not_limit_when_max_size_is_not_configured() {
        maxSize("1024");

        ContentSizeLimit.configure(new MockEnvironment());

        assertThat(ContentSizeLimit.maxSize()).isEqualTo(ContentSizeLimit.NO_LIMIT);
    }

    @Test
    void should_not_limit_without_environment() {
        maxSize("1024");

        ContentSizeLimit.configure(null);

        assertThat(ContentSizeLimit.maxSize()).isEqualTo(ContentSizeLimit.NO_LIMIT);
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "   ", "0", "0MB", "-1", "-10MB" })
    void should_not_limit_when_max_size_is_blank_zero_or_negative(String value) {
        maxSize("1024");

        maxSize(value);

        assertThat(ContentSizeLimit.maxSize()).isEqualTo(ContentSizeLimit.NO_LIMIT);
    }

    @ParameterizedTest
    @ValueSource(strings = { "ten", "10mb", "1.5MB", "10TBB", "99999999999999999999" })
    void should_reject_every_non_empty_body_when_max_size_is_not_a_size(String value) {
        maxSize(value);

        assertThat(ContentSizeLimit.maxSize()).isZero();
    }

    @Test
    void should_read_max_size_when_the_policy_context_is_initialized() {
        PolicyContextProvider provider = mock(PolicyContextProvider.class);
        when(provider.getComponent(Environment.class)).thenReturn(
            new MockEnvironment().withProperty(ContentSizeLimit.MAX_SIZE_KEY, "2048")
        );

        new GroovyInitializer().setPolicyContextProvider(provider);

        assertThat(ContentSizeLimit.maxSize()).isEqualTo(2048L);
    }
}
