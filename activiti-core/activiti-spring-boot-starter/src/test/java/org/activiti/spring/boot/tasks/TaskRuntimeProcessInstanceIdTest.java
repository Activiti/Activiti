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
package org.activiti.spring.boot.tasks;

import static org.assertj.core.api.Assertions.assertThat;

import org.activiti.api.process.model.ProcessInstance;
import org.activiti.api.process.model.builders.ProcessPayloadBuilder;
import org.activiti.api.process.runtime.ProcessRuntime;
import org.activiti.api.task.model.Task;
import org.activiti.api.task.model.builders.TaskPayloadBuilder;
import org.activiti.api.task.runtime.TaskRuntime;
import org.activiti.engine.TaskService;
import org.activiti.spring.boot.security.util.SecurityUtil;
import org.activiti.spring.boot.test.util.TaskCleanUpUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
public class TaskRuntimeProcessInstanceIdTest {

    private static final String SINGLE_TASK_PROCESS = "SingleTaskProcess";

    @Autowired
    private TaskRuntime taskRuntime;

    @Autowired
    private ProcessRuntime processRuntime;

    @Autowired
    private TaskService taskService;

    @Autowired
    private SecurityUtil securityUtil;

    @Autowired
    private TaskCleanUpUtil taskCleanUpUtil;

    @AfterEach
    public void taskCleanUp() {
        taskCleanUpUtil.cleanUpWithAdmin();
    }

    @Test
    public void standaloneTaskShouldPersistProcessInstanceId() {
        securityUtil.logInAs("garth");
        ProcessInstance process = processRuntime.start(
            ProcessPayloadBuilder.start().withProcessDefinitionKey(SINGLE_TASK_PROCESS).build()
        );

        Task created = taskRuntime.create(
            TaskPayloadBuilder.create()
                .withName("atask")
                .withAssignee("garth")
                .withProcessInstanceId(process.getId())
                .build()
        );

        assertThat(created.getProcessInstanceId()).isEqualTo(process.getId());
        assertThat(
            taskService.createTaskQuery().taskId(created.getId()).singleResult().getProcessInstanceId()
        ).isEqualTo(process.getId());

        taskRuntime.complete(TaskPayloadBuilder.complete().withTaskId(created.getId()).build());
        processRuntime.delete(ProcessPayloadBuilder.delete().withProcessInstance(process).build());
    }

    @Test
    public void standaloneTaskWithoutProcessInstanceIdShouldHaveNone() {
        securityUtil.logInAs("garth");
        Task created = taskRuntime.create(TaskPayloadBuilder.create().withName("atask").withAssignee("garth").build());

        assertThat(
            taskService.createTaskQuery().taskId(created.getId()).singleResult().getProcessInstanceId()
        ).isNull();

        taskRuntime.complete(TaskPayloadBuilder.complete().withTaskId(created.getId()).build());
    }
}
