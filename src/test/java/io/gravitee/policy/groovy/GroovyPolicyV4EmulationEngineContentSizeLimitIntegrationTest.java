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

import io.gravitee.apim.gateway.tests.sdk.annotations.GatewayTest;
import io.gravitee.apim.gateway.tests.sdk.policy.PolicyBuilder;
import io.gravitee.definition.model.ExecutionMode;
import io.gravitee.plugin.core.api.PluginManifest;
import io.gravitee.plugin.policy.PolicyPlugin;
import io.gravitee.policy.groovy.configuration.GroovyPolicyConfiguration;
import io.gravitee.policy.v3.groovy.GroovyPolicyV3ContentSizeLimitIntegrationTest;
import java.util.Map;

/**
 * Runs the content size limit tests of v2 APIs on the v4 emulation engine, which calls {@link GroovyPolicy} directly.
 *
 * @author GraviteeSource Team
 */
@GatewayTest(v2ExecutionMode = ExecutionMode.V4_EMULATION_ENGINE)
class GroovyPolicyV4EmulationEngineContentSizeLimitIntegrationTest extends GroovyPolicyV3ContentSizeLimitIntegrationTest {

    @Override
    public void loadPolicy(PluginManifest manifest, Map<String, PolicyPlugin> policies) {
        super.loadPolicy(manifest, policies);
        policies.put(policyName(), PolicyBuilder.build(policyName(), GroovyPolicy.class, GroovyPolicyConfiguration.class));
    }
}
