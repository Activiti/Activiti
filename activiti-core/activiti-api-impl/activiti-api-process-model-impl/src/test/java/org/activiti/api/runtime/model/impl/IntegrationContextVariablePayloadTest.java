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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class IntegrationContextVariablePayloadTest {

    @ParameterizedTest
    @MethodSource("variableMaps")
    void should_clearInboundVariablesIndependently(
        Map<String, Object> variables,
        boolean present,
        Map<String, Object> cleared
    ) {
        var context = new IntegrationContextImpl();
        context.setId("context");
        context.setProcessInstanceId("process");
        context.addInBoundVariables(variables);
        context.addOutBoundVariable("output", "retained");
        assertThat(context.hasInboundVariables()).isEqualTo(present);

        context.clearInBoundVariables();
        context.clearInBoundVariables();

        assertThat(context.hasInboundVariables()).isFalse();
        assertThat(context.getInBoundVariables()).isEqualTo(cleared);
        assertThat(context.hasOutboundVariables()).isTrue();
        assertThat(context.getOutBoundVariables()).containsEntry("output", "retained");
        assertThat(context.getId()).isEqualTo("context");
        assertThat(context.getProcessInstanceId()).isEqualTo("process");
    }

    @ParameterizedTest
    @MethodSource("variableMaps")
    void should_clearOutboundVariablesIndependently(
        Map<String, Object> variables,
        boolean present,
        Map<String, Object> cleared
    ) {
        var context = new IntegrationContextImpl();
        context.setId("context");
        context.setProcessInstanceId("process");
        context.addOutBoundVariables(variables);
        context.addInBoundVariable("input", "retained");
        assertThat(context.hasOutboundVariables()).isEqualTo(present);

        context.clearOutBoundVariables();
        context.clearOutBoundVariables();

        assertThat(context.hasOutboundVariables()).isFalse();
        assertThat(context.getOutBoundVariables()).isEqualTo(cleared);
        assertThat(context.hasInboundVariables()).isTrue();
        assertThat(context.getInBoundVariables()).containsEntry("input", "retained");
        assertThat(context.getId()).isEqualTo("context");
        assertThat(context.getProcessInstanceId()).isEqualTo("process");
    }

    @Test
    void should_preserveEmptyContext() {
        var context = new IntegrationContextImpl();
        assertThat(context.hasInboundVariables()).isFalse();
        assertThat(context.hasOutboundVariables()).isFalse();

        context.clearInBoundVariables();
        context.clearOutBoundVariables();

        assertThat(context.hasInboundVariables()).isFalse();
        assertThat(context.hasOutboundVariables()).isFalse();
    }

    static Stream<Arguments> variableMaps() {
        return Stream.of(
            arguments(new HashMap<>(), false, Map.of()),
            arguments(new HashMap<>(Map.of("payload", "secret")), true, Map.of()),
            arguments(new HashMap<>(Collections.singletonMap("payload", null)), true, Map.of()),
            arguments(Map.of("immutable", "secret"), true, Map.of())
        );
    }
}
