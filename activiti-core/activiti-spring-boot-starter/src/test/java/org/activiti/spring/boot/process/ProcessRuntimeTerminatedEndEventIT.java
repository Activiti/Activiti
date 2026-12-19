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
package org.activiti.spring.boot.process;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import org.activiti.api.process.model.ProcessInstance;
import org.activiti.api.process.model.builders.ProcessPayloadBuilder;
import org.activiti.api.process.runtime.ProcessRuntime;
import org.activiti.api.process.runtime.events.ProcessCancelledEvent;
import org.activiti.api.task.model.Task;
import org.activiti.spring.boot.security.util.SecurityUtil;
import org.activiti.spring.boot.tasks.TaskBaseRuntime;
import org.activiti.spring.boot.tasks.TaskRuntimeEventListeners;
import org.activiti.spring.boot.test.util.TaskCleanUpUtil;
import org.activiti.test.LocalEventSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
public class ProcessRuntimeTerminatedEndEventIT {

    private static final String PROCESS_TERMINATE_EVENT = "Process_KzwZAEl-";
    private static final String PARENT_TERMINATE_CALL_ACTIVITY = "parentTerminateEndEventCallActivity";
    private static final String CHILD_WAITING_USER_TASK = "childWaitingUserTask";
    private static final String TERMINATE_TASK_NAME = "Complete to terminate";
    private static final String TERMINATE_CAUSE = "Terminated by end event";
    public static final String LOGGED_USER = "user";

    @Autowired
    private TaskBaseRuntime taskBaseRuntime;

    @Autowired
    private ProcessBaseRuntime processBaseRuntime;

    @Autowired
    private ProcessRuntime processRuntime;

    @Autowired
    private TaskCleanUpUtil taskCleanUpUtil;

    @Autowired
    private SecurityUtil securityUtil;

    @Autowired
    private LocalEventSource localEventSource;

    @Autowired
    private TaskRuntimeEventListeners taskRuntimeEventListeners;

    @BeforeEach
    public void setUp() {
        localEventSource.clearEvents();
        securityUtil.logInAs(LOGGED_USER);
    }

    @AfterEach
    public void tearDown() {
        taskCleanUpUtil.cleanUpWithAdmin();
        localEventSource.clearEvents();
        taskRuntimeEventListeners.clearEvents();
    }

    @Test
    public void should_CancelledProcessesByTerminateEndEventsHaveCancellationReasonSet() {
        //given
        ProcessInstance processInstance = processRuntime.start(
            ProcessPayloadBuilder.start()
                .withProcessDefinitionKey(PROCESS_TERMINATE_EVENT)
                .withName("to be terminated")
                .withBusinessKey("My business key")
                .build()
        );

        List<Task> tasks = taskBaseRuntime.getTasks(processInstance);
        assertThat(tasks).hasSize(2);
        Task task2 = tasks.get(1);

        //when
        taskBaseRuntime.completeTask(task2.getId());

        //then
        List<Task> tasksAfterCompletion = taskBaseRuntime.getTasks(processInstance);
        assertThat(tasksAfterCompletion).hasSize(0);

        List<ProcessCancelledEvent> processCancelledEvents = localEventSource.getEvents(ProcessCancelledEvent.class);

        assertThat(processCancelledEvents).hasSize(1);
        ProcessCancelledEvent processCancelledEvent = processCancelledEvents.getFirst();
        assertThat(processCancelledEvent.getCause()).contains(TERMINATE_CAUSE);
        assertThat(processCancelledEvent.getEntity().getId()).isEqualTo(processInstance.getId());
        assertThat(processCancelledEvent.getEntity().getProcessDefinitionId()).isEqualTo(
            processInstance.getProcessDefinitionId()
        );
        assertThat(processCancelledEvent.getEntity().getName()).isEqualTo(processInstance.getName());
        assertThat(processCancelledEvent.getEntity().getBusinessKey()).isEqualTo(processInstance.getBusinessKey());
        assertThat(processCancelledEvent.getEntity().getStartDate()).isEqualTo(processInstance.getStartDate());
        assertThat(processCancelledEvent.getEntity().getInitiator()).isEqualTo(LOGGED_USER);
    }

    @Test
    public void should_emitProcessCancelledEventForParentAndActiveCalledChild_when_parentReachesTerminateEndEvent() {
        //given: parent started, its call activity branch has an active child waiting on a user task
        ProcessInstance parent = processBaseRuntime.startProcessWithProcessDefinitionKey(
            PARENT_TERMINATE_CALL_ACTIVITY
        );

        List<ProcessInstance> children = processBaseRuntime.getChildrenProcessInstances(parent.getId()).getContent();
        assertThat(children).hasSize(1);
        ProcessInstance child = children.getFirst();
        assertThat(child.getProcessDefinitionKey()).isEqualTo(CHILD_WAITING_USER_TASK);
        assertThat(child.getParentId()).isEqualTo(parent.getId());

        Task terminateTask = taskBaseRuntime
            .getTasks(parent)
            .stream()
            .filter(task -> TERMINATE_TASK_NAME.equals(task.getName()))
            .findFirst()
            .orElseThrow();

        //when: parent reaches the terminate end event while the child is still active
        taskBaseRuntime.completeTask(terminateTask.getId());

        //then: the child is gone from the runtime
        assertThat(processBaseRuntime.getChildrenProcessInstances(parent.getId()).getContent()).isEmpty();

        //and: one ProcessCancelledEvent per process instance, each with its own id and the terminate cause
        List<ProcessCancelledEvent> cancelledEvents = localEventSource.getEvents(ProcessCancelledEvent.class);

        assertThat(cancelledEvents)
            .extracting(event -> event.getEntity().getId(), event -> event.getEntity().getProcessDefinitionId())
            .containsExactlyInAnyOrder(
                tuple(parent.getId(), parent.getProcessDefinitionId()),
                tuple(child.getId(), child.getProcessDefinitionId())
            );
        assertThat(cancelledEvents).allSatisfy(event -> assertThat(event.getCause()).contains(TERMINATE_CAUSE));

        ProcessCancelledEvent childEvent = cancelledEvents
            .stream()
            .filter(event -> event.getEntity().getId().equals(child.getId()))
            .findFirst()
            .orElseThrow();
        assertThat(childEvent.getEntity().getParentId()).isEqualTo(parent.getId());
        assertThat(childEvent.getEntity().getProcessDefinitionKey()).isEqualTo(CHILD_WAITING_USER_TASK);
    }
}
