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
package io.gravitee.policy.v3.groovy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import io.gravitee.gateway.api.buffer.Buffer;
import io.gravitee.gateway.api.stream.BufferedReadWriteStream;
import io.gravitee.policy.api.PolicyChain;
import io.gravitee.policy.api.PolicyResult;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * @author GraviteeSource Team
 */
@ExtendWith(MockitoExtension.class)
class ContentSizeLimitingStreamTest {

    private static final PolicyResult TOO_LARGE = PolicyResult.failure("GROOVY_CONTENT_TOO_LARGE", 413, "Payload Too Large");

    @Mock
    private PolicyChain policyChain;

    private final List<String> written = new ArrayList<>();
    private boolean ended;
    private ContentSizeLimitingStream stream;

    @BeforeEach
    void setUp() {
        stream = new ContentSizeLimitingStream(new BufferedReadWriteStream(), 6, "request-id", policyChain, TOO_LARGE);
        stream.bodyHandler(chunk -> written.add(chunk.toString()));
        stream.endHandler(unused -> ended = true);
    }

    @Test
    void should_forward_chunks_and_end_up_to_max_size() {
        stream.write(Buffer.buffer("abc"));
        stream.write(Buffer.buffer("def"));
        stream.end();

        assertThat(written).containsExactly("abc", "def");
        assertThat(ended).isTrue();
        verify(policyChain, never()).streamFailWith(TOO_LARGE);
    }

    @Test
    void should_fail_once_and_drop_the_rest_when_exceeding_max_size() {
        stream.write(Buffer.buffer("abc"));
        stream.write(Buffer.buffer("defg"));
        stream.write(Buffer.buffer("h"));
        stream.end();

        assertThat(written).containsExactly("abc");
        assertThat(ended).isFalse();
        verify(policyChain).streamFailWith(TOO_LARGE);
    }
}
