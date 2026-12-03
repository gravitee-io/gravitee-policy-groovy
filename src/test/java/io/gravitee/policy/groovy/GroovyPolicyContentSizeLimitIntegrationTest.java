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

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.gravitee.policy.groovy.ContentSizeLimitTestSupport.captureLogs;
import static io.gravitee.policy.groovy.ContentSizeLimitTestSupport.maxSize;
import static io.gravitee.policy.groovy.ContentSizeLimitTestSupport.releaseLogs;
import static io.gravitee.policy.groovy.ContentSizeLimitTestSupport.resetMaxSize;
import static io.vertx.core.http.HttpMethod.POST;
import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.gravitee.apim.gateway.tests.sdk.AbstractPolicyTest;
import io.gravitee.apim.gateway.tests.sdk.annotations.DeployApi;
import io.gravitee.apim.gateway.tests.sdk.annotations.GatewayTest;
import io.gravitee.apim.gateway.tests.sdk.connector.EndpointBuilder;
import io.gravitee.apim.gateway.tests.sdk.connector.EntrypointBuilder;
import io.gravitee.common.http.MediaType;
import io.gravitee.gateway.api.http.HttpHeaderNames;
import io.gravitee.plugin.endpoint.EndpointConnectorPlugin;
import io.gravitee.plugin.endpoint.http.proxy.HttpProxyEndpointConnectorFactory;
import io.gravitee.plugin.entrypoint.EntrypointConnectorPlugin;
import io.gravitee.plugin.entrypoint.http.proxy.HttpProxyEntrypointConnectorFactory;
import io.gravitee.policy.groovy.configuration.GroovyPolicyConfiguration;
import io.reactivex.rxjava3.core.Single;
import io.vertx.core.json.JsonObject;
import io.vertx.rxjava3.core.buffer.Buffer;
import io.vertx.rxjava3.core.http.HttpClient;
import io.vertx.rxjava3.core.http.HttpClientRequest;
import io.vertx.rxjava3.core.http.HttpClientResponse;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * @author GraviteeSource Team
 */
@GatewayTest
class GroovyPolicyContentSizeLimitIntegrationTest extends AbstractPolicyTest<GroovyPolicy, GroovyPolicyConfiguration> {

    private static final String REQUEST_ID_HEADER = "X-Gravitee-Request-Id";

    private static final JsonObject GIVEN_CONTENT = new JsonObject(
        """
        {"message":"Hello World!"}
        """
    );

    private static final JsonObject EXPECTED_CONTENT = new JsonObject(
        """
        {"message":"Hello Universe!"}
        """
    );

    private static final int GIVEN_CONTENT_LENGTH = GIVEN_CONTENT.toString().length();

    @Override
    public void configureEntrypoints(Map<String, EntrypointConnectorPlugin<?, ?>> entrypoints) {
        entrypoints.putIfAbsent("http-proxy", EntrypointBuilder.build("http-proxy", HttpProxyEntrypointConnectorFactory.class));
    }

    @Override
    public void configureEndpoints(Map<String, EndpointConnectorPlugin<?, ?>> endpoints) {
        endpoints.putIfAbsent("http-proxy", EndpointBuilder.build("http-proxy", HttpProxyEndpointConnectorFactory.class));
    }

    @AfterEach
    void reset() {
        resetMaxSize();
    }

    private static Single<HttpClientResponse> postGivenContent(HttpClient client) {
        return client.rxRequest(POST, "/test").flatMap(request -> request.rxSend(GIVEN_CONTENT.toString()));
    }

    private static Single<HttpClientResponse> postWithoutBody(HttpClient client) {
        return client.rxRequest(POST, "/test").flatMap(HttpClientRequest::rxSend);
    }

    @Test
    @DeployApi("/apis/v4/api-request.json")
    void should_run_request_script_when_content_fits_max_size(HttpClient client) {
        maxSize(GIVEN_CONTENT_LENGTH);
        wiremock.stubFor(post("/team").willReturn(ok("")));

        postGivenContent(client)
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(200))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();

        wiremock.verify(
            1,
            postRequestedFor(urlPathEqualTo("/team"))
                .withHeader("X-Phase", equalTo("on-request"))
                .withRequestBody(equalToJson(EXPECTED_CONTENT.toString()))
        );
    }

    @Test
    @DeployApi("/apis/v4/api-request.json")
    void should_not_limit_request_content_when_max_size_is_negative(HttpClient client) {
        maxSize(-1);
        wiremock.stubFor(post("/team").willReturn(ok("")));

        postGivenContent(client)
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(200))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();

        wiremock.verify(1, postRequestedFor(urlPathEqualTo("/team")).withRequestBody(equalToJson(EXPECTED_CONTENT.toString())));
    }

    @Test
    @DeployApi("/apis/v4/api-request.json")
    void should_reject_request_content_when_max_size_is_not_a_size(HttpClient client) {
        maxSize("10mb");
        wiremock.stubFor(post("/team").willReturn(ok("")));

        postGivenContent(client)
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(413))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();

        wiremock.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    @DeployApi("/apis/v4/api-request.json")
    void should_reject_request_when_content_exceeds_max_size(HttpClient client) {
        maxSize(GIVEN_CONTENT_LENGTH - 1L);
        wiremock.stubFor(post("/team").willReturn(ok("")));

        postGivenContent(client)
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(413))
            .flatMap(HttpClientResponse::body)
            .doOnSuccess(body -> assertThat(body).hasToString("Payload Too Large"))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();

        wiremock.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    @DeployApi("/apis/v4/api-request.json")
    void should_log_request_id_when_content_exceeds_max_size(HttpClient client) {
        maxSize(GIVEN_CONTENT_LENGTH - 1L);
        wiremock.stubFor(post("/team").willReturn(ok("")));
        ListAppender<ILoggingEvent> logs = captureLogs();
        try {
            String requestId = postGivenContent(client)
                .map(response -> response.getHeader(REQUEST_ID_HEADER))
                .blockingGet();

            assertThat(requestId).isNotBlank();
            assertThat(logs.list)
                .extracting(ILoggingEvent::getFormattedMessage)
                .anySatisfy(message -> assertThat(message).contains(requestId).contains(" " + (GIVEN_CONTENT_LENGTH - 1) + " bytes"));
        } finally {
            releaseLogs(logs);
        }
    }

    @Test
    @DeployApi("/apis/v4/api-request.json")
    void should_reject_request_before_the_whole_content_is_received(HttpClient client) {
        maxSize(1024);
        wiremock.stubFor(post("/team").willReturn(ok("")));

        client
            .rxRequest(POST, "/test")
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

        wiremock.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    @DeployApi("/apis/v4/api-response.json")
    void should_run_response_script_when_content_fits_max_size(HttpClient client) {
        maxSize(GIVEN_CONTENT_LENGTH);
        wiremock.stubFor(post("/team").willReturn(okJson(GIVEN_CONTENT.toString())));

        postWithoutBody(client)
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(200))
            .flatMap(HttpClientResponse::body)
            .doOnSuccess(body -> assertThat(body).hasToString(EXPECTED_CONTENT.toString()))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();
    }

    @Test
    @DeployApi("/apis/v4/api-response.json")
    void should_fail_response_when_content_exceeds_max_size(HttpClient client) {
        maxSize(GIVEN_CONTENT_LENGTH - 1L);
        wiremock.stubFor(post("/team").willReturn(okJson(GIVEN_CONTENT.toString())));

        postWithoutBody(client)
            .doOnSuccess(response -> {
                assertThat(response.statusCode()).isEqualTo(500);
                assertThat(response.headers().names()).doesNotContain("X-Phase");
            })
            .flatMap(HttpClientResponse::body)
            .doOnSuccess(body -> assertThat(body).hasToString("Internal Server Error"))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();
    }

    @Test
    @DeployApi("/apis/v4/api-response.json")
    void should_not_limit_streamed_response(HttpClient client) {
        maxSize(16);
        String events = "data: first event\n\n".repeat(20);
        wiremock.stubFor(
            post("/team").willReturn(
                aResponse()
                    .withStatus(200)
                    .withHeader(HttpHeaderNames.CONTENT_TYPE, MediaType.TEXT_EVENT_STREAM)
                    .withBody(events)
                    .withChunkedDribbleDelay(4, 100)
            )
        );

        postWithoutBody(client)
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(200))
            .flatMap(HttpClientResponse::body)
            .doOnSuccess(body -> assertThat(body).hasToString(events))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();
    }

    @Test
    @DeployApi("/apis/v4/api-request-content-limit-template.json")
    void should_reject_request_with_content_too_large_key(HttpClient client) {
        maxSize(GIVEN_CONTENT_LENGTH - 1L);
        wiremock.stubFor(post("/team").willReturn(ok("")));

        postGivenContent(client)
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(413))
            .flatMap(HttpClientResponse::body)
            .doOnSuccess(body -> assertThat(body).hasToString("content too large template"))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();
    }

    @Test
    @DeployApi("/apis/v4/api-response-content-limit-template.json")
    void should_fail_response_with_content_too_large_key(HttpClient client) {
        maxSize(GIVEN_CONTENT_LENGTH - 1L);
        wiremock.stubFor(post("/team").willReturn(okJson(GIVEN_CONTENT.toString())));

        postWithoutBody(client)
            .doOnSuccess(response -> assertThat(response.statusCode()).isEqualTo(500))
            .flatMap(HttpClientResponse::body)
            .doOnSuccess(body -> assertThat(body).hasToString("content too large template"))
            .test()
            .awaitDone(5, TimeUnit.SECONDS)
            .assertComplete()
            .assertNoErrors();
    }
}
