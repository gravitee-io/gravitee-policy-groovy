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

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.env.Environment;
import org.springframework.lang.Nullable;
import org.springframework.util.unit.DataSize;

/**
 * Largest body, in bytes, that the policy aggregates for a content script, read from the gateway configuration.
 * The value is a number of bytes or a size with a unit ({@code 512KB}, {@code 10MB}). A value of zero or less, or no
 * value, leaves the body unbounded. A value that is not a size limits the body to zero bytes, so that a typo rejects
 * content scripts loudly instead of silently turning the limit off.
 *
 * @author GraviteeSource Team
 */
@Slf4j
public final class ContentSizeLimit {

    public static final String MAX_SIZE_KEY = "groovy.content.maxSize";

    public static final String CONTENT_TOO_LARGE_KEY = "GROOVY_CONTENT_TOO_LARGE";

    public static final String REQUEST_TOO_LARGE_MESSAGE = "Payload Too Large";

    public static final String RESPONSE_TOO_LARGE_MESSAGE = "Internal Server Error";

    /**
     * Returned by {@link #maxSize()} when the body is not limited.
     */
    public static final long NO_LIMIT = -1;

    /**
     * Returned by {@link #maxSize()} when the configured value is not a size: content scripts only accept empty bodies.
     */
    public static final long ONLY_EMPTY_BODIES = 0;

    private static volatile long maxSize = NO_LIMIT;

    private ContentSizeLimit() {}

    public static void configure(@Nullable Environment environment) {
        maxSize = readMaxSize(environment);
    }

    /**
     * @return the largest body allowed, in bytes, {@link #NO_LIMIT} or {@link #ONLY_EMPTY_BODIES}
     */
    public static long maxSize() {
        return maxSize;
    }

    public static void logExceeded(String requestId, long limit) {
        log.debug("Request {}: body exceeds the {} bytes allowed to Groovy content scripts, interrupting", requestId, limit);
    }

    private static long readMaxSize(@Nullable Environment environment) {
        if (environment == null) {
            return NO_LIMIT;
        }
        String value = environment.getProperty(MAX_SIZE_KEY);
        if (StringUtils.isBlank(value)) {
            return NO_LIMIT;
        }
        try {
            long bytes = DataSize.parse(value.trim()).toBytes();
            return bytes > 0 ? bytes : NO_LIMIT;
        } catch (IllegalArgumentException e) {
            log.error(
                "Invalid '{}' value '{}': expected a number of bytes or a size such as 10MB. Until it is fixed, Groovy " +
                    "content scripts reject every non-empty body.",
                MAX_SIZE_KEY,
                value,
                e
            );
            return ONLY_EMPTY_BODIES;
        }
    }
}
