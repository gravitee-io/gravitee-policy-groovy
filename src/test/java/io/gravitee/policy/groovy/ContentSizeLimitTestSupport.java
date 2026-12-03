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

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;
import org.springframework.mock.env.MockEnvironment;

/**
 * Sets {@code groovy.content.maxSize} for the tests that run the policy through the gateway.
 *
 * @author GraviteeSource Team
 */
public final class ContentSizeLimitTestSupport {

    private ContentSizeLimitTestSupport() {}

    public static void maxSize(long bytes) {
        maxSize(String.valueOf(bytes));
    }

    public static void maxSize(String value) {
        ContentSizeLimit.configure(new MockEnvironment().withProperty(ContentSizeLimit.MAX_SIZE_KEY, value));
    }

    public static void resetMaxSize() {
        ContentSizeLimit.configure(null);
    }

    /**
     * Captures the debug log of {@link ContentSizeLimit}, until {@link #releaseLogs(ListAppender)} is called.
     */
    public static ListAppender<ILoggingEvent> captureLogs() {
        Logger logger = (Logger) LoggerFactory.getLogger(ContentSizeLimit.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.setLevel(Level.DEBUG);
        logger.addAppender(appender);
        return appender;
    }

    public static void releaseLogs(ListAppender<ILoggingEvent> appender) {
        Logger logger = (Logger) LoggerFactory.getLogger(ContentSizeLimit.class);
        logger.detachAppender(appender);
        logger.setLevel(null);
    }
}
