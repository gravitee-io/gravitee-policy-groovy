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

/**
 * A class scripts may extend but whose members are not whitelisted: none of them may be reached through a script
 * subclass.
 */
public class NonWhitelistedBase {

    public static String staticValue = "static";
    private static String hidden = "hidden";
    public String instanceValue = "instance";

    public NonWhitelistedBase() {}

    public static String getStaticSecret() {
        return hidden;
    }

    public static void setStaticSecret(String value) {
        hidden = value;
    }

    public String getSecret() {
        return hidden;
    }

    public void setSecret(String value) {
        hidden = value;
    }

    static void reset() {
        staticValue = "static";
        hidden = "hidden";
    }

    static String hidden() {
        return hidden;
    }
}
