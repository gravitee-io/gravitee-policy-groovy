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

import io.gravitee.gateway.api.buffer.Buffer;
import io.gravitee.gateway.api.handler.Handler;
import io.gravitee.gateway.api.stream.BufferedReadWriteStream;
import io.gravitee.gateway.api.stream.ReadWriteStream;
import io.gravitee.policy.api.PolicyChain;
import io.gravitee.policy.api.PolicyResult;
import io.gravitee.policy.groovy.ContentSizeLimit;

/**
 * Counts the chunks written to a content stream and fails the policy chain as soon as they exceed the maximum size, so
 * the stream behind it never buffers more than that. Once failed, the remaining chunks and the end of the stream are
 * dropped.
 *
 * @author GraviteeSource Team
 */
class ContentSizeLimitingStream extends BufferedReadWriteStream {

    private final ReadWriteStream<Buffer> delegate;
    private final long maxSize;
    private final String requestId;
    private final PolicyChain policyChain;
    private final PolicyResult tooLarge;
    private long received;
    private boolean exceeded;

    ContentSizeLimitingStream(
        ReadWriteStream<Buffer> delegate,
        long maxSize,
        String requestId,
        PolicyChain policyChain,
        PolicyResult tooLarge
    ) {
        this.delegate = delegate;
        this.maxSize = maxSize;
        this.requestId = requestId;
        this.policyChain = policyChain;
        this.tooLarge = tooLarge;
    }

    @Override
    public ContentSizeLimitingStream bodyHandler(Handler<Buffer> bodyHandler) {
        delegate.bodyHandler(bodyHandler);
        return this;
    }

    @Override
    public ContentSizeLimitingStream endHandler(Handler<Void> endHandler) {
        delegate.endHandler(endHandler);
        return this;
    }

    @Override
    public ContentSizeLimitingStream write(Buffer chunk) {
        if (exceeded) {
            return this;
        }
        received += chunk.length();
        if (received > maxSize) {
            exceeded = true;
            ContentSizeLimit.logExceeded(requestId, maxSize);
            policyChain.streamFailWith(tooLarge);
            return this;
        }
        delegate.write(chunk);
        return this;
    }

    @Override
    public void end() {
        if (!exceeded) {
            delegate.end();
        }
    }
}
