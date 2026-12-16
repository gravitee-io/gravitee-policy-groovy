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

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toUnmodifiableList;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Stand-in for Access Management's class of the same name.
 */
public final class AuthorizationDetails {

    private final List<AuthorizationDetail> all;
    private final Map<String, List<AuthorizationDetail>> byType;

    private AuthorizationDetails(List<AuthorizationDetail> all) {
        this.all = List.copyOf(all);
        this.byType = all.stream().collect(groupingBy(AuthorizationDetail::getType, LinkedHashMap::new, toUnmodifiableList()));
    }

    public static AuthorizationDetails of(List<Map<String, Object>> elements) {
        return new AuthorizationDetails(elements.stream().map(AuthorizationDetail::new).toList());
    }

    public List<AuthorizationDetail> getAll() {
        return all;
    }

    public Map<String, List<AuthorizationDetail>> getByType() {
        return byType;
    }

    public Set<String> getTypes() {
        return byType.keySet();
    }

    public List<Map<String, Object>> getRaw() {
        return List.copyOf(all);
    }

    public boolean isEmpty() {
        return all.isEmpty();
    }
}
