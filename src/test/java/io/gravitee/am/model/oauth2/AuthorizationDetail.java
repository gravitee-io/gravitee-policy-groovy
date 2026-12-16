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
package io.gravitee.am.model.oauth2;

import java.util.AbstractMap;
import java.util.Map;
import java.util.Set;

/**
 * Stand-in for Access Management's class of the same name.
 */
public final class AuthorizationDetail extends AbstractMap<String, Object> {

    private final Map<String, Object> members;

    public AuthorizationDetail(Map<String, Object> members) {
        this.members = Map.copyOf(members);
    }

    @Override
    public Set<Entry<String, Object>> entrySet() {
        return members.entrySet();
    }

    @Override
    public Object get(Object key) {
        return members.get(key);
    }

    public String getType() {
        return (String) members.get("type");
    }
}
