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

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

class VariableInstanceImplTest {

    @ParameterizedTest
    @MethodSource("presentValues")
    void should_clearPresentValueAndPreserveMetadata(Object value) {
        var variable = new VariableInstanceImpl<>("payload", "json", value, "process", "task");
        var mapper = JsonMapper.builder().build();
        ObjectNode expected = mapper.valueToTree(variable);
        expected.putNull("value");
        assertThat(variable.hasValue()).isTrue();

        variable.clearValue();
        variable.clearValue();

        assertThat(variable.hasValue()).isFalse();
        assertThat(variable.getValue()).isNull();
        assertThat((ObjectNode) mapper.valueToTree(variable)).isEqualTo(expected);
        assertThat(variable.getName()).isEqualTo("payload");
        assertThat(variable.getType()).isEqualTo("json");
        assertThat(variable.getProcessInstanceId()).isEqualTo("process");
        assertThat(variable.getTaskId()).isEqualTo("task");
        assertThat(variable.isTaskVariable()).isTrue();
    }

    @Test
    void should_preserveAbsentValue() {
        Object value = null;
        var variable = new VariableInstanceImpl<>("payload", "json", value, "process", "task");
        assertThat(variable.hasValue()).isFalse();

        variable.clearValue();
        variable.clearValue();

        assertThat(variable.hasValue()).isFalse();
        assertThat(variable.getValue()).isNull();
    }

    static Stream<Object> presentValues() {
        return Stream.of("secret", "", false, 0, Map.of(), List.of(), Map.of("nested", "secret"));
    }
}
