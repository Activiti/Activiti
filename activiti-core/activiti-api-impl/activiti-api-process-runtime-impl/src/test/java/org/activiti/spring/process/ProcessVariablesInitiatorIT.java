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
package org.activiti.spring.process;

import static java.util.Collections.emptyMap;
import static java.util.Collections.singletonMap;
import static org.activiti.engine.impl.util.CollectionUtil.map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import org.activiti.api.runtime.shared.identity.UserGroupManager;
import org.activiti.bpmn.model.StartEvent;
import org.activiti.engine.*;
import org.activiti.engine.repository.ProcessDefinition;
import org.activiti.spring.process.model.Extension;
import org.activiti.spring.process.model.ProcessExtensionModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
public class ProcessVariablesInitiatorIT {

    @Autowired
    private ProcessExtensionResourceReader reader;

    @Autowired
    private ProcessVariablesInitiator processVariablesInitiator;

    @MockitoBean
    private ProcessExtensionService processExtensionService;

    @MockitoBean
    private UserGroupManager userGroupManager;

    @MockitoBean
    private RepositoryService repositoryService;

    @MockitoBean
    private RuntimeService runtimeService;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private ManagementService managementService;

    @SpringBootApplication
    static class Application {}

    @Test
    public void calculateVariablesFromExtensionFileShouldReturnVariablesWithDefaultValues() throws Exception {
        //given
        try (
            InputStream inputStream = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream("processes/default-vars-extensions.json")
        ) {
            ProcessExtensionModel extension = reader.read(inputStream);

            ProcessDefinition processDefinition = mock(ProcessDefinition.class);
            given(processExtensionService.getExtensionsFor(processDefinition)).willReturn(
                extension.getExtensions("Process_DefaultVarsProcess")
            );
            given(processExtensionService.hasExtensionsFor(processDefinition)).willReturn(true);
            given(processDefinition.getKey()).willReturn("Process_DefaultVarsProcess");

            //when
            Map<String, Object> variables = processVariablesInitiator.calculateVariablesFromExtensionFile(
                processDefinition,
                null
            );

            //then
            assertThat(variables)
                .containsEntry("name", "Nobody")
                .containsEntry("positionInTheQueue", 10)
                .doesNotContainKeys("age"); // age has no default value, so it won't be created
        }
    }

    @Test
    public void calculateVariablesFromExtensionFileShouldGivePriorityToProvidedValuesOverDefaultValues() throws Exception {
        //given
        try (
            InputStream inputStream = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream("processes/default-vars-extensions.json")
        ) {
            ProcessExtensionModel extension = reader.read(inputStream);

            ProcessDefinition processDefinition = mock(ProcessDefinition.class);
            given(processExtensionService.getExtensionsFor(processDefinition)).willReturn(
                extension.getExtensions("Process_DefaultVarsProcess")
            );
            given(processExtensionService.hasExtensionsFor(processDefinition)).willReturn(true);
            given(processDefinition.getKey()).willReturn("Process_DefaultVarsProcess");

            //when
            Map<String, Object> variables = processVariablesInitiator.calculateVariablesFromExtensionFile(
                processDefinition,
                singletonMap("name", "Peter")
            );

            //then
            assertThat(variables)
                .containsEntry(
                    "name", // value for variable "name" has been provided,
                    "Peter"
                ) // so default value should be ignored.
                .containsEntry("positionInTheQueue", 10);
        }
    }

    @Test
    public void calculateVariablesFromExtensionFileShouldThrowExceptionWhenMandatoryVariableIsMissing() throws Exception {
        //given
        try (
            InputStream inputStream = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream("processes/initial-vars-extensions.json")
        ) {
            ProcessExtensionModel extension = reader.read(inputStream);

            ProcessDefinition processDefinition = mock(ProcessDefinition.class);
            given(processExtensionService.getExtensionsFor(processDefinition)).willReturn(
                extension.getExtensions("Process_initialVarsProcess")
            );
            given(processExtensionService.hasExtensionsFor(processDefinition)).willReturn(true);
            given(processDefinition.getKey()).willReturn("Process_initialVarsProcess");

            //when
            Throwable thrownException = catchThrowable(() ->
                processVariablesInitiator.calculateVariablesFromExtensionFile(processDefinition, emptyMap())
            );

            //then
            assertThat(thrownException)
                .isInstanceOf(ActivitiException.class)
                .hasMessageContaining("Can't start process")
                .hasMessageContaining("without required variables - age");
        }
    }

    @Test
    public void calculateVariablesFromExtensionFileShouldThrowExceptionWhenProvidedValueHasNotTheSameTypeAsInTheDefinition() throws Exception {
        //given
        try (
            InputStream inputStream = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream("processes/initial-vars-extensions.json")
        ) {
            ProcessExtensionModel extension = reader.read(inputStream);

            ProcessDefinition processDefinition = mock(ProcessDefinition.class);
            given(processExtensionService.getExtensionsFor(processDefinition)).willReturn(
                extension.getExtensions("Process_initialVarsProcess")
            );
            given(processExtensionService.hasExtensionsFor(processDefinition)).willReturn(true);
            given(processDefinition.getKey()).willReturn("Process_initialVarsProcess");

            //when
            Throwable thrownException = catchThrowable(() ->
                processVariablesInitiator.calculateVariablesFromExtensionFile(
                    processDefinition,
                    singletonMap("age", "invalidNumber")
                )
            );

            //then
            assertThat(thrownException)
                .isInstanceOf(ActivitiException.class)
                .hasMessageContaining("Can't start process")
                .hasMessageContaining("as variables fail type validation - age");
        }
    }

    @Test
    public void calculateVariablesFromExtensionFileShouldReturnMapWhenVariableIsJson() throws Exception {
        try (
            InputStream inputStream = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream("processes/variable-mapping-all-extensions.json")
        ) {
            ProcessExtensionModel extension = reader.read(inputStream);

            ProcessDefinition processDefinition = mock(ProcessDefinition.class);
            given(processExtensionService.getExtensionsFor(processDefinition)).willReturn(
                extension.getExtensions("taskVariableMappingAll")
            );
            given(processExtensionService.hasExtensionsFor(processDefinition)).willReturn(true);
            given(processDefinition.getKey()).willReturn("taskVariableMappingAll");
            LinkedHashMap<String, Object> mappedJson = new LinkedHashMap<>();
            mappedJson.put("field1", "myString");

            //when
            Map<String, Object> variables = processVariablesInitiator.calculateVariablesFromExtensionFile(
                processDefinition,
                null
            );

            //then
            assertThat(variables).containsOnly(
                entry("process_variable_inputmap_1", "myString"),
                entry("process_variable_json_type_1", mappedJson),
                entry("process_variable_json_type_2", mappedJson)
            );
        }
    }

    @Test
    public void calculateVariablesFromExtensionFileShouldAcceptNullValuesForBigdecimalAndJson() throws Exception {
        try (
            InputStream inputStream = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream("processes/default-vars-extensions.json")
        ) {
            ProcessExtensionModel extension = reader.read(inputStream);

            ProcessDefinition processDefinition = mock(ProcessDefinition.class);
            given(processExtensionService.getExtensionsFor(processDefinition)).willReturn(
                extension.getExtensions("Process_DefaultVarsProcess")
            );
            given(processExtensionService.hasExtensionsFor(processDefinition)).willReturn(true);
            given(processDefinition.getKey()).willReturn("Process_DefaultVarsProcess");

            Map<String, Object> variables = processVariablesInitiator.calculateVariablesFromExtensionFile(
                processDefinition,
                map("name", "Peter", "height-meters", null, "jsonvar", null)
            );

            assertThat(variables)
                .containsEntry("name", "Peter")
                .containsEntry("height-meters", null)
                .containsEntry("jsonvar", null)
                .containsEntry("positionInTheQueue", 10);
        }
    }

    @Test
    public void calculateOutputVariablesShouldMapObjectPropertyToStringVariableWithSameName() throws Exception {
        try (
            InputStream inputStream = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream("processes/start-output-mapping-extensions.json")
        ) {
            ProcessExtensionModel extension = reader.read(inputStream);
            Extension processExtension = extension.getExtensions("Process_startOutputMapping");

            ProcessDefinition processDefinition = mock(ProcessDefinition.class);
            given(processExtensionService.getExtensionsFor(processDefinition)).willReturn(processExtension);
            given(processExtensionService.getExtensionsForId("process-definition-id")).willReturn(processExtension);
            given(processExtensionService.hasExtensionsFor(processDefinition)).willReturn(true);
            given(processDefinition.getId()).willReturn("process-definition-id");
            given(processDefinition.getKey()).willReturn("Process_startOutputMapping");

            StartEvent startEvent = new StartEvent();
            startEvent.setId("startEvent");

            Map<String, Object> variables = processVariablesInitiator.calculateOutputVariables(
                singletonMap("approvalOutcome", map("id", "approved", "name", "Approved")),
                processDefinition,
                startEvent
            );

            assertThat(variables).containsOnly(entry("approvalOutcome", "Approved"));
        }
    }

    @Test
    public void calculateOutputVariablesShouldRejectUnmappedObjectForStringVariableWhenOutputMappingExists() throws Exception {
        try (
            InputStream inputStream = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream("processes/start-output-mapping-extensions.json")
        ) {
            ProcessExtensionModel extension = reader.read(inputStream);
            Extension processExtension = extension.getExtensions("Process_startOutputMapping");

            ProcessDefinition processDefinition = mock(ProcessDefinition.class);
            given(processExtensionService.getExtensionsFor(processDefinition)).willReturn(processExtension);
            given(processExtensionService.getExtensionsForId("process-definition-id")).willReturn(processExtension);
            given(processExtensionService.hasExtensionsFor(processDefinition)).willReturn(true);
            given(processDefinition.getId()).willReturn("process-definition-id");
            given(processDefinition.getKey()).willReturn("Process_startOutputMapping");

            StartEvent startEvent = new StartEvent();
            startEvent.setId("startEvent");

            Throwable thrownException = catchThrowable(() ->
                processVariablesInitiator.calculateOutputVariables(
                    map(
                        "approvalOutcome",
                        map("id", "approved", "name", "Approved"),
                        "unmappedOutcome",
                        map("id", "rejected", "name", "Rejected")
                    ),
                    processDefinition,
                    startEvent
                )
            );

            assertThat(thrownException)
                .isInstanceOf(ActivitiException.class)
                .hasMessageContaining("as variables fail type validation - unmappedOutcome");
        }
    }

    @Test
    public void calculateOutputVariablesShouldKeepDeclaredUnmappedVariablesWhenOutputMappingExists() throws Exception {
        try (
            InputStream inputStream = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream("processes/start-output-mapping-extensions.json")
        ) {
            ProcessExtensionModel extension = reader.read(inputStream);
            Extension processExtension = extension.getExtensions("Process_startOutputMapping");

            ProcessDefinition processDefinition = mock(ProcessDefinition.class);
            given(processExtensionService.getExtensionsFor(processDefinition)).willReturn(processExtension);
            given(processExtensionService.getExtensionsForId("process-definition-id")).willReturn(processExtension);
            given(processExtensionService.hasExtensionsFor(processDefinition)).willReturn(true);
            given(processDefinition.getId()).willReturn("process-definition-id");
            given(processDefinition.getKey()).willReturn("Process_startOutputMapping");

            StartEvent startEvent = new StartEvent();
            startEvent.setId("startEvent");

            Map<String, Object> variables = processVariablesInitiator.calculateOutputVariables(
                map(
                    "approvalOutcome",
                    map("id", "approved", "name", "Approved"),
                    "contents",
                    java.util.List.of(singletonMap("sys_id", "123")),
                    "undeclaredFormField",
                    "ignored"
                ),
                processDefinition,
                startEvent
            );

            assertThat(variables)
                .containsEntry("approvalOutcome", "Approved")
                .containsEntry("contents", java.util.List.of(singletonMap("sys_id", "123")))
                .doesNotContainKey("undeclaredFormField");
        }
    }
}
