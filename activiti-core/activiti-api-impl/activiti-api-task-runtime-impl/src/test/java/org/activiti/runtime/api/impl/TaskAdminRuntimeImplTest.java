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
package org.activiti.runtime.api.impl;

import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import org.activiti.api.runtime.shared.NotFoundException;
import org.activiti.api.runtime.shared.query.Page;
import org.activiti.api.runtime.shared.security.SecurityManager;
import org.activiti.api.task.model.Task;
import org.activiti.api.task.model.payloads.AssignTasksPayload;
import org.activiti.api.task.model.results.TaskAssignmentResult;
import org.activiti.engine.ActivitiException;
import org.activiti.engine.ActivitiIllegalArgumentException;
import org.activiti.engine.ActivitiObjectNotFoundException;
import org.activiti.engine.TaskService;
import org.activiti.engine.impl.persistence.entity.TaskEntityImpl;
import org.activiti.runtime.api.model.impl.APITaskConverter;
import org.activiti.runtime.api.model.impl.APIVariableInstanceConverter;
import org.activiti.spring.process.ProcessExtensionService;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskAdminRuntimeImplTest {

    @Mock
    private TaskService taskService;

    @Mock
    private APIVariableInstanceConverter variableInstanceConverter;

    @Mock
    private TaskRuntimeHelper taskRuntimeHelper;

    @Mock
    private SecurityManager securityManager;

    @Mock
    private ProcessExtensionService processExtensionService;

    private APITaskConverter taskConverter;

    private TaskAdminRuntimeImpl taskAdminRuntime;

    @BeforeEach
    void setUp() {
        taskConverter = spy(new APITaskConverter(taskService, processExtensionService));
        taskAdminRuntime = new TaskAdminRuntimeImpl(
            taskService,
            taskConverter,
            variableInstanceConverter,
            taskRuntimeHelper,
            securityManager
        );
    }

    @Test
    void should_assignOneTask() {
        final String taskId = "taskId";
        final String oldAssignee = "hruser";
        final String newAssignee = "newAssignee";
        AssignTasksPayload assignTasksPayload = new AssignTasksPayload(List.of(taskId), newAssignee);

        TaskEntityImpl task = new TaskEntityImpl();
        task.setId(taskId);
        task.setAssignee(oldAssignee);
        when(taskRuntimeHelper.getInternalTask(taskId)).thenReturn(task);

        Page<Task> tasks = taskAdminRuntime.assignMultiple(assignTasksPayload);

        verify(taskService).setAssignee(taskId, newAssignee);
        Assertions.assertThat(tasks.getContent()).hasSize(1);
        Assertions.assertThat(tasks.getContent()).extracting(Task::getId).containsExactly(taskId);
    }

    @Test
    void should_assignMultipleTasks() {
        final String taskId1 = "taskId1";
        final String taskId2 = "taskId2";
        final String oldAssignee = "hruser";
        final String newAssignee = "newAssignee";
        AssignTasksPayload assignTasksPayload = new AssignTasksPayload(List.of(taskId1, taskId2), newAssignee);

        TaskEntityImpl task1 = new TaskEntityImpl();
        task1.setId(taskId1);
        task1.setAssignee(oldAssignee);
        when(taskRuntimeHelper.getInternalTask(taskId1)).thenReturn(task1);

        TaskEntityImpl task2 = new TaskEntityImpl();
        task2.setId(taskId2);
        task2.setAssignee(oldAssignee);
        when(taskRuntimeHelper.getInternalTask(taskId2)).thenReturn(task2);

        Page<Task> tasks = taskAdminRuntime.assignMultiple(assignTasksPayload);

        verify(taskService).setAssignee(taskId1, newAssignee);
        verify(taskService).setAssignee(taskId2, newAssignee);
        Assertions.assertThat(tasks.getContent()).hasSize(2);
        Assertions.assertThat(tasks.getContent()).extracting(Task::getId).contains(taskId1, taskId2);
    }

    @Test
    void should_notAssign_when_listIsEmpty() {
        final String assignee = "hruser";
        AssignTasksPayload assignTasksPayload = new AssignTasksPayload(List.of(), assignee);

        Page<Task> tasks = taskAdminRuntime.assignMultiple(assignTasksPayload);

        Assertions.assertThat(tasks.getContent()).isEmpty();
    }

    @Test
    void should_returnSuccessResultsInRequestOrder_when_allTasksAreAssignable() {
        final String newAssignee = "newAssignee";
        stubInternalTask("taskId2");
        stubInternalTask("taskId1");

        List<TaskAssignmentResult> results = taskAdminRuntime.assignMultipleWithResults(
            new AssignTasksPayload(List.of("taskId2", "taskId1"), newAssignee)
        );

        verify(taskService).setAssignee("taskId2", newAssignee);
        verify(taskService).setAssignee("taskId1", newAssignee);
        Assertions.assertThat(results)
            .extracting(TaskAssignmentResult::getTaskId, TaskAssignmentResult::getStatus, result ->
                result.getTask().getId()
            )
            .containsExactly(
                tuple("taskId2", TaskAssignmentResult.Status.SUCCESS, "taskId2"),
                tuple("taskId1", TaskAssignmentResult.Status.SUCCESS, "taskId1")
            );
    }

    @Test
    void should_assignRemainingTasksAndReportNotFound_when_oneTaskIsMissing() {
        final String newAssignee = "newAssignee";
        stubInternalTask("taskId1");
        stubInternalTask("taskId3");
        lenient()
            .doThrow(new ActivitiObjectNotFoundException("Cannot find task with id missingTaskId"))
            .when(taskService)
            .setAssignee("missingTaskId", newAssignee);

        List<TaskAssignmentResult> results = taskAdminRuntime.assignMultipleWithResults(
            new AssignTasksPayload(List.of("taskId1", "missingTaskId", "taskId3"), newAssignee)
        );

        verify(taskService).setAssignee("taskId1", newAssignee);
        verify(taskService).setAssignee("missingTaskId", newAssignee);
        verify(taskService).setAssignee("taskId3", newAssignee);
        Assertions.assertThat(results)
            .extracting(
                TaskAssignmentResult::getTaskId,
                TaskAssignmentResult::getStatus,
                TaskAssignmentResult::getErrorType,
                TaskAssignmentResult::getErrorMessage
            )
            .containsExactly(
                tuple("taskId1", TaskAssignmentResult.Status.SUCCESS, null, null),
                tuple(
                    "missingTaskId",
                    TaskAssignmentResult.Status.FAILED,
                    TaskAssignmentResult.ErrorType.NOT_FOUND,
                    "Cannot find task with id missingTaskId"
                ),
                tuple("taskId3", TaskAssignmentResult.Status.SUCCESS, null, null)
            );
        Assertions.assertThat(results.get(1).getTask()).isNull();
    }

    @Test
    void should_reportInvalidState_when_taskIsSuspended() {
        final String newAssignee = "newAssignee";
        doThrow(new ActivitiException("Cannot execute operation: task is suspended"))
            .when(taskService)
            .setAssignee("taskId", newAssignee);

        List<TaskAssignmentResult> results = taskAdminRuntime.assignMultipleWithResults(
            new AssignTasksPayload(List.of("taskId"), newAssignee)
        );

        Assertions.assertThat(results)
            .extracting(
                TaskAssignmentResult::getTaskId,
                TaskAssignmentResult::getStatus,
                TaskAssignmentResult::getErrorType,
                TaskAssignmentResult::getErrorMessage
            )
            .containsExactly(
                tuple(
                    "taskId",
                    TaskAssignmentResult.Status.FAILED,
                    TaskAssignmentResult.ErrorType.INVALID_STATE,
                    "Cannot execute operation: task is suspended"
                )
            );
    }

    @Test
    void should_reportInvalidArgument_when_taskIdIsNull() {
        final String newAssignee = "newAssignee";
        doThrow(new ActivitiIllegalArgumentException("taskId is null"))
            .when(taskService)
            .setAssignee(null, newAssignee);

        List<TaskAssignmentResult> results = taskAdminRuntime.assignMultipleWithResults(
            new AssignTasksPayload(Collections.singletonList(null), newAssignee)
        );

        Assertions.assertThat(results)
            .extracting(
                TaskAssignmentResult::getTaskId,
                TaskAssignmentResult::getStatus,
                TaskAssignmentResult::getErrorType,
                TaskAssignmentResult::getErrorMessage
            )
            .containsExactly(
                tuple(
                    null,
                    TaskAssignmentResult.Status.FAILED,
                    TaskAssignmentResult.ErrorType.INVALID_ARGUMENT,
                    "taskId is null"
                )
            );
    }

    @Test
    void should_reportUnexpectedWithGenericMessage_when_unexpectedErrorOccurs() {
        final String newAssignee = "newAssignee";
        doThrow(new RuntimeException("Connection refused by jdbc:postgresql://internal-host/activiti"))
            .when(taskService)
            .setAssignee("taskId", newAssignee);

        List<TaskAssignmentResult> results = taskAdminRuntime.assignMultipleWithResults(
            new AssignTasksPayload(List.of("taskId"), newAssignee)
        );

        Assertions.assertThat(results)
            .extracting(
                TaskAssignmentResult::getTaskId,
                TaskAssignmentResult::getStatus,
                TaskAssignmentResult::getErrorType,
                TaskAssignmentResult::getErrorMessage
            )
            .containsExactly(
                tuple(
                    "taskId",
                    TaskAssignmentResult.Status.FAILED,
                    TaskAssignmentResult.ErrorType.UNEXPECTED,
                    "Unexpected error while assigning task taskId"
                )
            );
    }

    @Test
    void should_assignOnceInFirstSeenOrder_when_taskIdsRepeat() {
        final String newAssignee = "newAssignee";
        stubInternalTask("taskId2");
        stubInternalTask("taskId1");

        List<TaskAssignmentResult> results = taskAdminRuntime.assignMultipleWithResults(
            new AssignTasksPayload(List.of("taskId2", "taskId1", "taskId2"), newAssignee)
        );

        verify(taskService, times(1)).setAssignee("taskId2", newAssignee);
        verify(taskService, times(1)).setAssignee("taskId1", newAssignee);
        Assertions.assertThat(results)
            .extracting(TaskAssignmentResult::getTaskId)
            .containsExactly("taskId2", "taskId1");
    }

    @Test
    void should_reportSuccessWithoutTask_when_readAfterAssignFails() {
        final String newAssignee = "newAssignee";
        when(taskRuntimeHelper.getInternalTask("taskId")).thenThrow(
            new NotFoundException("Unable to find task for the given id: taskId")
        );

        List<TaskAssignmentResult> results = taskAdminRuntime.assignMultipleWithResults(
            new AssignTasksPayload(List.of("taskId"), newAssignee)
        );

        verify(taskService).setAssignee("taskId", newAssignee);
        Assertions.assertThat(results)
            .extracting(
                TaskAssignmentResult::getTaskId,
                TaskAssignmentResult::getStatus,
                TaskAssignmentResult::getTask,
                TaskAssignmentResult::getErrorType
            )
            .containsExactly(tuple("taskId", TaskAssignmentResult.Status.SUCCESS, null, null));
    }

    @Test
    void should_returnEmptyResults_when_taskIdsAreEmpty() {
        List<TaskAssignmentResult> results = taskAdminRuntime.assignMultipleWithResults(
            new AssignTasksPayload(List.of(), "newAssignee")
        );

        Assertions.assertThat(results).isEmpty();
    }

    @Test
    void should_returnEmptyResults_when_taskIdsAreMissing() {
        List<TaskAssignmentResult> results = taskAdminRuntime.assignMultipleWithResults(
            new AssignTasksPayload(null, "newAssignee")
        );

        Assertions.assertThat(results).isEmpty();
    }

    private void stubInternalTask(String taskId) {
        TaskEntityImpl task = new TaskEntityImpl();
        task.setId(taskId);
        when(taskRuntimeHelper.getInternalTask(taskId)).thenReturn(task);
    }
}
