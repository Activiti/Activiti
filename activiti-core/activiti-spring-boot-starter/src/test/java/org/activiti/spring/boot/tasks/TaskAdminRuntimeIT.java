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

import static java.util.Collections.singletonMap;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.stream.IntStream;
import org.activiti.api.process.model.ProcessInstance;
import org.activiti.api.process.model.builders.ProcessPayloadBuilder;
import org.activiti.api.process.model.builders.StartProcessPayloadBuilder;
import org.activiti.api.process.runtime.ProcessAdminRuntime;
import org.activiti.api.runtime.shared.query.Pageable;
import org.activiti.api.task.model.Task;
import org.activiti.api.task.model.builders.TaskPayloadBuilder;
import org.activiti.api.task.model.events.TaskRuntimeEvent;
import org.activiti.api.task.model.payloads.AssignTaskPayload;
import org.activiti.api.task.model.payloads.AssignTasksPayload;
import org.activiti.api.task.model.payloads.CompleteTaskPayload;
import org.activiti.api.task.model.results.TaskAssignmentResult;
import org.activiti.api.task.runtime.TaskAdminRuntime;
import org.activiti.engine.delegate.event.ActivitiEventDispatcher;
import org.activiti.engine.impl.TaskServiceImpl;
import org.activiti.engine.impl.cfg.CommandExecutorImpl;
import org.activiti.engine.impl.cfg.ProcessEngineConfigurationImpl;
import org.activiti.engine.impl.history.HistoryManager;
import org.activiti.engine.impl.interceptor.Command;
import org.activiti.engine.impl.interceptor.CommandContext;
import org.activiti.engine.impl.interceptor.CommandInterceptor;
import org.activiti.engine.impl.persistence.entity.TaskEntity;
import org.activiti.engine.impl.persistence.entity.TaskEntityImpl;
import org.activiti.engine.impl.persistence.entity.TaskEntityManager;
import org.activiti.engine.impl.persistence.entity.TaskEntityManagerImpl;
import org.activiti.runtime.api.impl.TaskAdminRuntimeImpl;
import org.activiti.spring.boot.security.util.SecurityUtil;
import org.activiti.spring.boot.test.util.ProcessCleanUpUtil;
import org.activiti.test.LocalEventSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class TaskAdminRuntimeIT {

    @Nested
    class AutowiredITs {

        private static final String ADMIN = "admin";

        private static final String INITIAL_ASSIGNEE = "user";

        private static final String NEW_ASSIGNEE = "garth";

        private static final String UNKNOWN_TASK_ID = "unknown-task-id";

        private static final int LARGE_BATCH_SIZE = 1000;

        @Autowired
        private ProcessCleanUpUtil processCleanUpUtil;

        @Autowired
        private ProcessAdminRuntime processAdminRuntime;

        @Autowired
        private TaskAdminRuntime taskAdminRuntime;

        @Autowired
        private SecurityUtil securityUtil;

        @Autowired
        private LocalEventSource localEventSource;

        @Autowired
        private PlatformTransactionManager transactionManager;

        @BeforeEach
        void setUp() {
            securityUtil.logInAs(ADMIN);
        }

        @AfterEach
        void taskCleanUp() {
            processCleanUpUtil.cleanUpWithAdmin();
        }

        @Test
        void should_returnLastCreatedTaskByProcessInstanceIdAndTaskDefinitionKey() {
            ProcessInstance processInstance = processAdminRuntime.start(
                ProcessPayloadBuilder.start().withProcessDefinitionKey("Process_at2zjUes").build()
            );
            Task task = taskAdminRuntime.tasks(Pageable.of(0, 1)).getContent().getFirst();

            Task retrievedTask = taskAdminRuntime.lastCreatedTaskByProcessInstanceIdAndTaskDefinitionKey(
                processInstance.getId(),
                task.getTaskDefinitionKey()
            );
            assertThat(retrievedTask).isEqualTo(task);
        }

        @Test
        void should_returnLastCreatedTaskByProcessInstanceIdAndTaskDefinitionKey_whenTaskIsInALoop() {
            String taskDefinitionKey = "Task_125yjke";
            final ProcessInstance processInstance = processAdminRuntime.start(
                new StartProcessPayloadBuilder().withProcessDefinitionKey("Process_N4qkN051N").build()
            );
            Task task1 = taskAdminRuntime.lastCreatedTaskByProcessInstanceIdAndTaskDefinitionKey(
                processInstance.getId(),
                taskDefinitionKey
            );

            //complete task and provide a value that causes a loop back
            taskAdminRuntime.complete(
                new CompleteTaskPayload(task1.getId(), singletonMap("formInput", "provided-it1"))
            );

            Task task2 = taskAdminRuntime.lastCreatedTaskByProcessInstanceIdAndTaskDefinitionKey(
                processInstance.getId(),
                taskDefinitionKey
            );
            assertThat(task2).satisfies(t -> {
                assertThat(t.getId()).isNotEqualTo(task1.getId());
                assertThat(t.getProcessInstanceId()).isEqualTo(processInstance.getId());
                assertThat(t.getTaskDefinitionKey()).isEqualTo(taskDefinitionKey);
            });
        }

        @Test
        void should_keepAssignedTasksAndReportFailures_when_listMixesOutcomes() {
            Task taskA = startTask();
            Task taskB = startTask();
            Task completedTask = startTask();
            taskAdminRuntime.complete(TaskPayloadBuilder.complete().withTaskId(completedTask.getId()).build());
            Task suspendedTask = startTask();
            processAdminRuntime.suspend(ProcessPayloadBuilder.suspend(suspendedTask.getProcessInstanceId()));
            assertThat(taskA.getAssignee()).isEqualTo(INITIAL_ASSIGNEE);

            List<TaskAssignmentResult> results = taskAdminRuntime.assignMultipleWithResults(
                new AssignTasksPayload(
                    List.of(
                        taskA.getId(),
                        UNKNOWN_TASK_ID,
                        completedTask.getId(),
                        suspendedTask.getId(),
                        taskB.getId(),
                        taskA.getId()
                    ),
                    NEW_ASSIGNEE
                )
            );

            assertThat(results)
                .extracting(
                    TaskAssignmentResult::getTaskId,
                    TaskAssignmentResult::getStatus,
                    TaskAssignmentResult::getErrorType
                )
                .containsExactly(
                    tuple(taskA.getId(), TaskAssignmentResult.Status.SUCCESS, null),
                    tuple(
                        UNKNOWN_TASK_ID,
                        TaskAssignmentResult.Status.FAILED,
                        TaskAssignmentResult.ErrorType.NOT_FOUND
                    ),
                    tuple(
                        completedTask.getId(),
                        TaskAssignmentResult.Status.FAILED,
                        TaskAssignmentResult.ErrorType.NOT_FOUND
                    ),
                    tuple(
                        suspendedTask.getId(),
                        TaskAssignmentResult.Status.FAILED,
                        TaskAssignmentResult.ErrorType.INVALID_STATE
                    ),
                    tuple(taskB.getId(), TaskAssignmentResult.Status.SUCCESS, null)
                );
            assertThat(results.getFirst().getTask().getAssignee()).isEqualTo(NEW_ASSIGNEE);
            assertThat(taskAdminRuntime.task(taskA.getId()).getAssignee()).isEqualTo(NEW_ASSIGNEE);
            assertThat(taskAdminRuntime.task(taskB.getId()).getAssignee()).isEqualTo(NEW_ASSIGNEE);
            assertThat(taskAdminRuntime.task(suspendedTask.getId()).getAssignee()).isEqualTo(INITIAL_ASSIGNEE);
        }

        @Test
        void should_keepAssignedTasks_when_calledInsideAnOuterTransaction() {
            Task taskA = startTask();
            Task taskB = startTask();

            List<TaskAssignmentResult> results = new TransactionTemplate(transactionManager).execute(status ->
                taskAdminRuntime.assignMultipleWithResults(
                    new AssignTasksPayload(List.of(taskA.getId(), UNKNOWN_TASK_ID, taskB.getId()), NEW_ASSIGNEE)
                )
            );

            assertThat(results)
                .extracting(TaskAssignmentResult::getStatus)
                .containsExactly(
                    TaskAssignmentResult.Status.SUCCESS,
                    TaskAssignmentResult.Status.FAILED,
                    TaskAssignmentResult.Status.SUCCESS
                );
            assertThat(taskAdminRuntime.task(taskA.getId()).getAssignee()).isEqualTo(NEW_ASSIGNEE);
            assertThat(taskAdminRuntime.task(taskB.getId()).getAssignee()).isEqualTo(NEW_ASSIGNEE);
        }

        @Test
        void should_publishAssignedEventsOnlyForAssignedTasks_when_listMixesOutcomes() {
            Task taskA = startTask();
            Task taskB = startTask();
            localEventSource.clearEvents();

            taskAdminRuntime.assignMultipleWithResults(
                new AssignTasksPayload(
                    List.of(taskA.getId(), UNKNOWN_TASK_ID, taskB.getId(), taskA.getId()),
                    NEW_ASSIGNEE
                )
            );

            assertThat(localEventSource.getEvents(TaskRuntimeEvent.TaskEvents.TASK_ASSIGNED))
                .extracting(event -> ((Task) event.getEntity()).getId())
                .containsExactly(taskA.getId(), taskB.getId());
        }

        @Test
        void should_reportSuccessWithoutAssignedEvent_when_taskIsAlreadyAssignedToTargetUser() {
            Task task = startTask();
            localEventSource.clearEvents();

            List<TaskAssignmentResult> results = taskAdminRuntime.assignMultipleWithResults(
                new AssignTasksPayload(List.of(task.getId()), INITIAL_ASSIGNEE)
            );

            assertThat(results)
                .extracting(TaskAssignmentResult::getStatus, result -> result.getTask().getAssignee())
                .containsExactly(tuple(TaskAssignmentResult.Status.SUCCESS, INITIAL_ASSIGNEE));
            assertThat(localEventSource.getEvents(TaskRuntimeEvent.TaskEvents.TASK_ASSIGNED)).isEmpty();
        }

        @Test
        void should_assignEveryTaskInFirstSeenOrder_when_requestHasOneThousandTasks() {
            List<Task> tasks = IntStream.range(0, LARGE_BATCH_SIZE)
                .mapToObj(index -> startTask())
                .toList();
            List<String> taskIds = tasks.stream().map(Task::getId).toList();
            localEventSource.clearEvents();

            List<TaskAssignmentResult> results = taskAdminRuntime.assignMultipleWithResults(
                new AssignTasksPayload(taskIds, NEW_ASSIGNEE)
            );

            assertThat(results).extracting(TaskAssignmentResult::getTaskId).containsExactlyElementsOf(taskIds);
            assertThat(results).allSatisfy(result -> {
                assertThat(result.getStatus()).isEqualTo(TaskAssignmentResult.Status.SUCCESS);
                assertThat(result.getTask().getAssignee()).isEqualTo(NEW_ASSIGNEE);
            });
            assertThat(localEventSource.getEvents(TaskRuntimeEvent.TaskEvents.TASK_ASSIGNED))
                .extracting(event -> ((Task) event.getEntity()).getId())
                .containsExactlyElementsOf(taskIds);
            tasks.forEach(task ->
                processAdminRuntime.delete(
                    ProcessPayloadBuilder.delete()
                        .withProcessInstanceId(task.getProcessInstanceId())
                        .withReason("test clean up")
                        .build()
                )
            );
        }

        @Test
        void should_denyBulkAssignment_when_userIsNotAdmin() {
            Task task = startTask();
            securityUtil.logInAs(INITIAL_ASSIGNEE);

            Throwable throwable = catchThrowable(() ->
                taskAdminRuntime.assignMultipleWithResults(new AssignTasksPayload(List.of(task.getId()), NEW_ASSIGNEE))
            );

            assertThat(throwable).isInstanceOf(AccessDeniedException.class);
            securityUtil.logInAs(ADMIN);
            assertThat(taskAdminRuntime.task(task.getId()).getAssignee()).isEqualTo(INITIAL_ASSIGNEE);
        }

        private Task startTask() {
            ProcessInstance processInstance = processAdminRuntime.start(
                ProcessPayloadBuilder.start().withProcessDefinitionKey("Process_at2zjUes").build()
            );
            return taskAdminRuntime
                .tasks(
                    Pageable.of(0, 1),
                    TaskPayloadBuilder.tasks().withProcessInstanceId(processInstance.getId()).build()
                )
                .getContent()
                .getFirst();
        }
    }

    @Test
    void assign_should_sendExactlyOneEvent_when_wasAlreadyAssignedBefore() {
        String taskId = "test-task-id";
        String assignee = "test-assignee";

        ActivitiEventDispatcher eventDispatcher = mock();
        CommandContext commandContext = mock();
        CommandInterceptor interceptor = mock();
        ProcessEngineConfigurationImpl processEngineConfiguration = mock();
        TaskEntity task = new TaskEntityImpl();
        task.setSuspensionState(1);
        task.setAssignee("old-assignee");
        HistoryManager historyManager = mock();

        AssignTaskPayload payload = new AssignTaskPayload(taskId, assignee);
        TaskServiceImpl taskService = new TaskServiceImpl(processEngineConfiguration);
        TaskEntityManager taskEntityManager = new TaskEntityManagerImpl(processEngineConfiguration, mock());

        when(eventDispatcher.isEnabled()).thenReturn(true);
        when(processEngineConfiguration.getEventDispatcher()).thenReturn(eventDispatcher);
        when(processEngineConfiguration.getListenerNotificationHelper()).thenReturn(mock());
        when(processEngineConfiguration.getClock()).thenReturn(mock());
        when(commandContext.getTaskEntityManager()).thenReturn(taskEntityManager);
        when(commandContext.getHistoryManager()).thenReturn(historyManager);
        when(commandContext.getProcessEngineConfiguration()).thenReturn(processEngineConfiguration);
        when(processEngineConfiguration.getHistoryManager()).thenReturn(historyManager);
        when(taskEntityManager.findById(any())).thenReturn(task);
        when(interceptor.execute(any(), any())).thenAnswer(
            (Answer<Void>) invocation -> {
                Command<Void> command = invocation.getArgument(1);
                command.execute(commandContext);
                return null;
            }
        );

        taskService.setCommandExecutor(new CommandExecutorImpl(mock(), interceptor));
        TaskAdminRuntime taskAdminRuntime = new TaskAdminRuntimeImpl(taskService, mock(), mock(), mock(), mock());

        taskAdminRuntime.assign(payload);

        verify(eventDispatcher, times(1)).dispatchEvent(any());
        verify(eventDispatcher).dispatchEvent(argThat(event -> event.getType().name().equals("TASK_ASSIGNED")));
    }
}
