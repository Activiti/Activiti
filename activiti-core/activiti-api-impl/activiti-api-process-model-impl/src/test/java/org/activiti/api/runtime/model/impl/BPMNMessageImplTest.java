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
package org.activiti.api.runtime.model.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.activiti.api.process.model.payloads.MessageEventPayload;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

class BPMNMessageImplTest {

    @ParameterizedTest
    @MethodSource("variableMaps")
    void should_delegateVariableClearingAndPreserveSerializedMetadata(Map<String, Object> variables, boolean present) {
        var payload = new MessageEventPayload("notification", "correlation", "business", variables);
        var event = new BPMNMessageImpl("activity");
        event.setProcessInstanceId("process");
        event.setProcessDefinitionId("definition");
        event.setMessagePayload(payload);
        var originalVariables = new HashMap<>(variables);
        String id = payload.getId();
        var mapper = JsonMapper.builder().build();
        ObjectNode expected = (ObjectNode) mapper.valueToTree(event);
        expected.withObject("/messagePayload").set("variables", mapper.createObjectNode());
        assertThat(payload.hasVariables()).isEqualTo(present);
        assertThat(event.hasVariables()).isEqualTo(present);

        event.clearVariables();
        event.clearVariables();

        assertThat(payload.hasVariables()).isFalse();
        assertThat(event.hasVariables()).isFalse();
        assertThat(payload.getVariables()).isEmpty();
        assertThat(variables).isEqualTo(originalVariables);
        assertThat(event.getMessagePayload()).isSameAs(payload);
        assertThat(payload.getId()).isEqualTo(id);
        assertThat(payload.getName()).isEqualTo("notification");
        assertThat(payload.getCorrelationKey()).isEqualTo("correlation");
        assertThat(payload.getBusinessKey()).isEqualTo("business");
        assertThat((ObjectNode) mapper.valueToTree(event)).isEqualTo(expected);
    }

    @Test
    void should_preserveNullVariableMap() {
        Map<String, Object> variables = null;
        var payload = new MessageEventPayload("notification", "correlation", "business", variables);
        var event = new BPMNMessageImpl("activity");
        event.setMessagePayload(payload);
        assertThat(event.hasVariables()).isFalse();
        assertThat(payload.hasVariables()).isFalse();

        event.clearVariables();
        event.clearVariables();

        assertThat(event.hasVariables()).isFalse();
        assertThat(payload.hasVariables()).isFalse();
        assertThat(payload.getVariables()).isNull();
    }

    @Test
    void should_preserveMissingPayload() {
        var event = new BPMNMessageImpl("activity");
        assertThat(event.hasVariables()).isFalse();

        event.clearVariables();
        event.clearVariables();

        assertThat(event.hasVariables()).isFalse();
        assertThat(event.getMessagePayload()).isNull();
        assertThat(event.getElementId()).isEqualTo("activity");
    }

    static Stream<Arguments> variableMaps() {
        return Stream.of(
            arguments(Map.of(), false),
            arguments(Map.of("input", "secret"), true),
            arguments(new HashMap<>(Map.of("input", "secret")), true),
            arguments(Collections.singletonMap("input", null), true)
        );
    }
}
