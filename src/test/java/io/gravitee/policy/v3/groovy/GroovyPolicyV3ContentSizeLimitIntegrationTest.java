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

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.gravitee.policy.groovy.ContentSizeLimitTestSupport.maxSize;
import static io.gravitee.policy.groovy.ContentSizeLimitTestSupport.resetMaxSize;
import static io.vertx.core.http.HttpMethod.POST;
import static org.assertj.core.api.Assertions.assertThat;

import io.gravitee.apim.gateway.tests.sdk.AbstractPolicyTest;
import io.gravitee.apim.gateway.tests.sdk.annotations.DeployApi;
import io.gravitee.apim.gateway.tests.sdk.annotations.GatewayTest;
import io.gravitee.definition.model.ExecutionMode;
import io.gravitee.gateway.api.http.HttpHeaderNames;
import io.gravitee.policy.groovy.configuration.GroovyPolicyConfiguration;
import io.vertx.rxjava3.core.buffer.Buffer;
import io.vertx.rxjava3.core.http.HttpClient;
import io.vertx.rxjava3.core.http.HttpClientRequest;
import io.vertx.rxjava3.core.http.HttpClientResponse;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * @author GraviteeSource Team
 */
@GatewayTest(v2ExecutionMode = ExecutionMode.V3)
public class GroovyPolicyV3ContentSizeLimitIntegrationTest extends AbstractPolicyTest<GroovyPolicyV3, GroovyPolicyConfiguration> {

    private static final String GIVEN_CONTENT = "{\"message\":\"Hello World!\"}";

    private static final String EXPECTED_CONTENT = "{\"message\":\"Hello Universe!\"}";

    @AfterEach
    void reset() {
        resetMaxSize();
    }

    @Test
    @DeployApi("/apis/v3/api-pre.json")
    void should_run_request_content_script_when_content_fits_max_size(HttpClient client) {
        maxSize(GIVEN_CONTENT.length());
        wiremock.stubFor(post("/team").willReturn(ok("")));

        client
            .rxRequest(POST, "/api-pre")
            .flatMap(request -> request.rxSend(GIVEN_CONTENT))
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(200))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();

        wiremock.verify(1, postRequestedFor(urlPathEqualTo("/team")).withRequestBody(equalToJson(EXPECTED_CONTENT)));
    }

    @Test
    @DeployApi("/apis/v3/api-pre.json")
    void should_not_limit_request_content_when_max_size_is_negative(HttpClient client) {
        maxSize(-1);
        wiremock.stubFor(post("/team").willReturn(ok("")));

        client
            .rxRequest(POST, "/api-pre")
            .flatMap(request -> request.rxSend(GIVEN_CONTENT))
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(200))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();

        wiremock.verify(1, postRequestedFor(urlPathEqualTo("/team")).withRequestBody(equalToJson(EXPECTED_CONTENT)));
    }

    @Test
    @DeployApi("/apis/v3/api-pre.json")
    void should_reject_request_content_when_max_size_is_not_a_size(HttpClient client) {
        maxSize("10mb");
        wiremock.stubFor(post("/team").willReturn(ok("")));

        client
            .rxRequest(POST, "/api-pre")
            .flatMap(request -> request.rxSend(GIVEN_CONTENT))
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(413))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();

        wiremock.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    @DeployApi("/apis/v3/api-pre.json")
    void should_reject_request_when_content_exceeds_max_size(HttpClient client) {
        maxSize(GIVEN_CONTENT.length() - 1L);
        wiremock.stubFor(post("/team").willReturn(ok("")));

        client
            .rxRequest(POST, "/api-pre")
            .flatMap(request -> request.rxSend(GIVEN_CONTENT))
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(413))
            .flatMap(HttpClientResponse::body)
            .doOnSuccess(body -> assertThat(body.toString()).contains("Payload Too Large"))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();

        wiremock.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    @DeployApi("/apis/v3/api-pre.json")
    void should_reject_request_before_the_whole_content_is_received(HttpClient client) {
        maxSize(1024);
        wiremock.stubFor(post("/team").willReturn(ok("")));

        client
            .rxRequest(POST, "/api-pre")
            .flatMap(request -> {
                request.setChunked(true);
                // The request is never ended: only a check made while the chunks arrive can answer it.
                return request.rxWrite(Buffer.buffer(new byte[2048])).andThen(request.response());
            })
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(413))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();
    }

    @Test
    @DeployApi("/apis/v3/api-post.json")
    void should_run_response_content_script_when_content_fits_max_size(HttpClient client) {
        maxSize(GIVEN_CONTENT.length());
        wiremock.stubFor(post("/team").willReturn(okJson(GIVEN_CONTENT)));

        client
            .rxRequest(POST, "/api-post")
            .map(request -> request.putHeader(HttpHeaderNames.ACCEPT.toString(), "*/*"))
            .flatMap(HttpClientRequest::rxSend)
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(200))
            .flatMap(HttpClientResponse::body)
            .doOnSuccess(body -> assertThat(body).hasToString(EXPECTED_CONTENT))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();
    }

    @Test
    @DeployApi("/apis/v3/api-post.json")
    void should_fail_response_when_content_exceeds_max_size(HttpClient client) {
        maxSize(GIVEN_CONTENT.length() - 1L);
        wiremock.stubFor(post("/team").willReturn(okJson(GIVEN_CONTENT)));

        client
            .rxRequest(POST, "/api-post")
            .map(request -> request.putHeader(HttpHeaderNames.ACCEPT.toString(), "*/*"))
            .flatMap(HttpClientRequest::rxSend)
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(500))
            .flatMap(HttpClientResponse::body)
            .doOnSuccess(body -> assertThat(body.toString()).contains("Internal Server Error").doesNotContain("Hello"))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();
    }

    @Test
    @DeployApi("/apis/v3/api-pre-content-limit-template.json")
    void should_reject_request_with_content_too_large_key(HttpClient client) {
        maxSize(GIVEN_CONTENT.length() - 1L);
        wiremock.stubFor(post("/team").willReturn(ok("")));

        client
            .rxRequest(POST, "/api-pre")
            .flatMap(request -> request.rxSend(GIVEN_CONTENT))
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(413))
            .flatMap(HttpClientResponse::body)
            .doOnSuccess(body -> assertThat(body).hasToString("content too large template"))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();
    }

    @Test
    @DeployApi("/apis/v3/api-post-content-limit-template.json")
    void should_fail_response_with_content_too_large_key(HttpClient client) {
        maxSize(GIVEN_CONTENT.length() - 1L);
        wiremock.stubFor(post("/team").willReturn(okJson(GIVEN_CONTENT)));

        client
            .rxRequest(POST, "/api-post")
            .map(request -> request.putHeader(HttpHeaderNames.ACCEPT.toString(), "*/*"))
            .flatMap(HttpClientRequest::rxSend)
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(500))
            .flatMap(HttpClientResponse::body)
            .doOnSuccess(body -> assertThat(body).hasToString("content too large template"))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();
    }
}
