/*
 * Copyright 2010-2026 Hyland Software, Inc. and its affiliates.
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
package org.activiti.api.process.model.payloads;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.activiti.api.model.shared.Payload;

public class SignalPayload implements Payload {

    private String id;
    private String name;
    private Map<String, Object> variables = new HashMap<>();

    public SignalPayload() {
        this.id = UUID.randomUUID().toString();
    }

    public SignalPayload(String name, Map<String, Object> variables) {
        this();
        this.name = name;
        this.variables = variables;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public boolean hasVariables() {
        return variables != null && !variables.isEmpty();
    }

    public void clearVariables() {
        if (variables != null) {
            variables = new HashMap<>();
        }
    }

    public void setVariables(Map<String, Object> variables) {
        this.variables = variables;
    }
}
