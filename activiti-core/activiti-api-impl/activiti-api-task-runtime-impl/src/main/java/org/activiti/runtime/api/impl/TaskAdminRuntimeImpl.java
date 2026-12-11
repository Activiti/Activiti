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

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;
import org.activiti.api.model.shared.model.VariableInstance;
import org.activiti.api.runtime.shared.NotFoundException;
import org.activiti.api.runtime.shared.query.Page;
import org.activiti.api.runtime.shared.query.Pageable;
import org.activiti.api.runtime.shared.security.SecurityManager;
import org.activiti.api.task.model.Task;
import org.activiti.api.task.model.builders.TaskPayloadBuilder;
import org.activiti.api.task.model.impl.TaskImpl;
import org.activiti.api.task.model.payloads.AssignTaskPayload;
import org.activiti.api.task.model.payloads.AssignTasksPayload;
import org.activiti.api.task.model.payloads.CandidateGroupsPayload;
import org.activiti.api.task.model.payloads.CandidateUsersPayload;
import org.activiti.api.task.model.payloads.ClaimTaskPayload;
import org.activiti.api.task.model.payloads.CompleteTaskPayload;
import org.activiti.api.task.model.payloads.CreateTaskVariablePayload;
import org.activiti.api.task.model.payloads.DeleteTaskPayload;
import org.activiti.api.task.model.payloads.GetTaskVariablesPayload;
import org.activiti.api.task.model.payloads.GetTasksPayload;
import org.activiti.api.task.model.payloads.ReleaseTaskPayload;
import org.activiti.api.task.model.payloads.UpdateTaskPayload;
import org.activiti.api.task.model.payloads.UpdateTaskVariablePayload;
import org.activiti.api.task.model.results.TaskAssignmentResult;
import org.activiti.api.task.runtime.TaskAdminRuntime;
import org.activiti.engine.ActivitiException;
import org.activiti.engine.ActivitiIllegalArgumentException;
import org.activiti.engine.ActivitiObjectNotFoundException;
import org.activiti.engine.TaskService;
import org.activiti.engine.task.IdentityLink;
import org.activiti.engine.task.IdentityLinkType;
import org.activiti.engine.task.TaskQuery;
import org.activiti.runtime.api.model.impl.APITaskConverter;
import org.activiti.runtime.api.model.impl.APIVariableInstanceConverter;
import org.activiti.runtime.api.query.impl.PageImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@PreAuthorize("hasAnyRole('ACTIVITI_ADMIN','APPLICATION_MANAGER')")
public class TaskAdminRuntimeImpl implements TaskAdminRuntime {

    private static final Logger logger = LoggerFactory.getLogger(TaskAdminRuntimeImpl.class);

    private final TaskService taskService;

    private final APITaskConverter taskConverter;

    private final APIVariableInstanceConverter variableInstanceConverter;

    private final TaskRuntimeHelper taskRuntimeHelper;

    private final SecurityManager securityManager;

    public TaskAdminRuntimeImpl(
        TaskService taskService,
        APITaskConverter taskConverter,
        APIVariableInstanceConverter variableInstanceConverter,
        TaskRuntimeHelper taskRuntimeHelper,
        SecurityManager securityManager
    ) {
        this.taskService = taskService;
        this.taskConverter = taskConverter;
        this.variableInstanceConverter = variableInstanceConverter;
        this.taskRuntimeHelper = taskRuntimeHelper;
        this.securityManager = securityManager;
    }

    @Override
    public Task task(String taskId) {
        return taskConverter.from(taskRuntimeHelper.getInternalTask(taskId));
    }

    @Override
    public Page<Task> tasks(Pageable pageable) {
        return tasks(pageable, TaskPayloadBuilder.tasks().build());
    }

    @Override
    public Page<Task> tasks(Pageable pageable, GetTasksPayload getTasksPayload) {
        TaskQuery taskQuery = taskService.createTaskQuery();

        if (getTasksPayload.getProcessInstanceId() != null) {
            taskQuery = taskQuery.processInstanceId(getTasksPayload.getProcessInstanceId());
        }
        if (getTasksPayload.getParentTaskId() != null) {
            taskQuery = taskQuery.taskParentTaskId(getTasksPayload.getParentTaskId());
        }

        List<Task> tasks = taskConverter.from(taskQuery.listPage(pageable.getStartIndex(), pageable.getMaxItems()));
        return new PageImpl<>(tasks, Math.toIntExact(taskQuery.count()));
    }

    @Override
    public Task lastCreatedTaskByProcessInstanceIdAndTaskDefinitionKey(
        String processInstanceId,
        String taskDefinitionKey
    ) {
        TaskQuery taskQuery = taskService
            .createTaskQuery()
            .processInstanceId(processInstanceId)
            .taskDefinitionKey(taskDefinitionKey)
            .orderByTaskCreateTime()
            .desc();
        org.activiti.engine.task.Task task = taskQuery.singleResult();
        if (task == null) {
            throw new NotFoundException(
                "Unable to find task by given processInstanceId: " +
                    processInstanceId +
                    " and taskDefinitionKey: " +
                    taskDefinitionKey
            );
        }
        return taskConverter.from(task);
    }

    @Override
    public Task update(UpdateTaskPayload updateTaskPayload) {
        return taskRuntimeHelper.applyUpdateTaskPayload(true, updateTaskPayload);
    }

    @Override
    public Task delete(DeleteTaskPayload deleteTaskPayload) {
        //      we might need to create an empty shell with the task ID and Status only
        Task task = task(deleteTaskPayload.getTaskId());

        TaskImpl deletedTaskData = new TaskImpl(task.getId(), task.getName(), Task.TaskStatus.CANCELLED);

        String authenticatedUserId = securityManager.getAuthenticatedUserId();

        if (!deleteTaskPayload.hasReason()) {
            deleteTaskPayload.setReason("Task deleted by " + authenticatedUserId);
        }

        taskService.deleteTask(deleteTaskPayload.getTaskId(), deleteTaskPayload.getReason(), true);
        return deletedTaskData;
    }

    @Override
    public List<VariableInstance> variables(GetTaskVariablesPayload getTaskVariablesPayload) {
        return variableInstanceConverter.from(
            taskRuntimeHelper.getInternalTaskVariables(getTaskVariablesPayload.getTaskId()).values()
        );
    }

    @Override
    public void createVariable(CreateTaskVariablePayload createTaskVariablePayload) {
        taskRuntimeHelper.createVariable(true, createTaskVariablePayload);
    }

    @Override
    public void updateVariable(UpdateTaskVariablePayload updateTaskVariablePayload) {
        taskRuntimeHelper.updateVariable(true, updateTaskVariablePayload);
    }

    @Override
    public Task complete(CompleteTaskPayload completeTaskPayload) {
        Task task = task(completeTaskPayload.getTaskId());
        if (task == null) {
            throw new IllegalStateException(
                "Task with id: " + completeTaskPayload.getTaskId() + " cannot be completed because it cannot be found."
            );
        }

        taskRuntimeHelper.handleCompleteTaskPayload(completeTaskPayload);

        TaskImpl competedTaskData = new TaskImpl(task.getId(), task.getName(), Task.TaskStatus.COMPLETED);
        taskService.complete(completeTaskPayload.getTaskId(), completeTaskPayload.getVariables(), true);
        return competedTaskData;
    }

    @Override
    public Task claim(ClaimTaskPayload claimTaskPayload) {
        taskService.claim(claimTaskPayload.getTaskId(), claimTaskPayload.getAssignee());

        return task(claimTaskPayload.getTaskId());
    }

    @Override
    public Task release(ReleaseTaskPayload releaseTaskPayload) {
        taskService.unclaim(releaseTaskPayload.getTaskId());
        return task(releaseTaskPayload.getTaskId());
    }

    @Override
    public Task assign(AssignTaskPayload assignTaskPayload) {
        return assign(assignTaskPayload.getTaskId(), assignTaskPayload.getAssignee());
    }

    @Transactional
    @Override
    public Page<Task> assignMultiple(AssignTasksPayload assignTasksPayload) {
        if (assignTasksPayload != null && assignTasksPayload.getTaskIds() != null) {
            List<Task> tasks = assignTasksPayload
                .getTaskIds()
                .stream()
                .map(taskId -> assign(taskId, assignTasksPayload.getAssignee()))
                .collect(Collectors.toList());
            return new PageImpl<>(tasks, tasks.size());
        }
        return new PageImpl<>(List.of(), 0);
    }

    private Task assign(String taskId, String assignee) {
        taskService.setAssignee(taskId, assignee);
        return task(taskId);
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @Override
    public List<TaskAssignmentResult> assignMultipleWithResults(AssignTasksPayload assignTasksPayload) {
        if (assignTasksPayload == null || assignTasksPayload.getTaskIds() == null) {
            return List.of();
        }
        return new LinkedHashSet<>(assignTasksPayload.getTaskIds())
            .stream()
            .map(taskId -> assignWithResult(taskId, assignTasksPayload.getAssignee()))
            .toList();
    }

    private TaskAssignmentResult assignWithResult(String taskId, String assignee) {
        try {
            taskService.setAssignee(taskId, assignee);
        } catch (RuntimeException exception) {
            return assignmentFailure(taskId, exception);
        }
        try {
            return TaskAssignmentResult.success(taskId, task(taskId));
        } catch (RuntimeException exception) {
            return TaskAssignmentResult.success(taskId, null);
        }
    }

    private TaskAssignmentResult assignmentFailure(String taskId, RuntimeException exception) {
        TaskAssignmentResult.ErrorType errorType = errorTypeOf(exception);
        if (errorType == TaskAssignmentResult.ErrorType.UNEXPECTED) {
            logger.error("Unexpected error while assigning task {}", taskId, exception);
            return TaskAssignmentResult.failure(taskId, errorType, "Unexpected error while assigning task " + taskId);
        }
        return TaskAssignmentResult.failure(taskId, errorType, exception.getMessage());
    }

    private TaskAssignmentResult.ErrorType errorTypeOf(RuntimeException exception) {
        if (exception instanceof ActivitiObjectNotFoundException || exception instanceof NotFoundException) {
            return TaskAssignmentResult.ErrorType.NOT_FOUND;
        }
        if (exception instanceof ActivitiIllegalArgumentException) {
            return TaskAssignmentResult.ErrorType.INVALID_ARGUMENT;
        }
        if (exception instanceof ActivitiException || exception instanceof IllegalStateException) {
            return TaskAssignmentResult.ErrorType.INVALID_STATE;
        }
        return TaskAssignmentResult.ErrorType.UNEXPECTED;
    }

    @Override
    public void addCandidateUsers(CandidateUsersPayload candidateUsersPayload) {
        if (candidateUsersPayload.getCandidateUsers() != null && !candidateUsersPayload.getCandidateUsers().isEmpty()) {
            for (String u : candidateUsersPayload.getCandidateUsers()) {
                taskService.addCandidateUser(candidateUsersPayload.getTaskId(), u);
            }
        }
    }

    @Override
    public void deleteCandidateUsers(CandidateUsersPayload candidateUsersPayload) {
        if (candidateUsersPayload.getCandidateUsers() != null && !candidateUsersPayload.getCandidateUsers().isEmpty()) {
            for (String u : candidateUsersPayload.getCandidateUsers()) {
                taskService.deleteCandidateUser(candidateUsersPayload.getTaskId(), u);
            }
        }
    }

    @Override
    public void addCandidateGroups(CandidateGroupsPayload candidateGroupsPayload) {
        if (
            candidateGroupsPayload.getCandidateGroups() != null &&
            !candidateGroupsPayload.getCandidateGroups().isEmpty()
        ) {
            for (String g : candidateGroupsPayload.getCandidateGroups()) {
                taskService.addCandidateGroup(candidateGroupsPayload.getTaskId(), g);
            }
        }
    }

    @Override
    public void deleteCandidateGroups(CandidateGroupsPayload candidateGroupsPayload) {
        if (
            candidateGroupsPayload.getCandidateGroups() != null &&
            !candidateGroupsPayload.getCandidateGroups().isEmpty()
        ) {
            for (String g : candidateGroupsPayload.getCandidateGroups()) {
                taskService.deleteCandidateGroup(candidateGroupsPayload.getTaskId(), g);
            }
        }
    }

    @Override
    public List<String> userCandidates(String taskId) {
        List<IdentityLink> identityLinks = getIdentityLinks(taskId);
        List<String> userCandidates = new ArrayList<>();
        if (identityLinks != null) {
            for (IdentityLink i : identityLinks) {
                if (i.getUserId() != null) {
                    if (i.getType().equals(IdentityLinkType.CANDIDATE)) {
                        userCandidates.add(i.getUserId());
                    }
                }
            }
        }
        return userCandidates;
    }

    @Override
    public List<String> groupCandidates(String taskId) {
        List<IdentityLink> identityLinks = getIdentityLinks(taskId);
        List<String> groupCandidates = new ArrayList<>();
        if (identityLinks != null) {
            for (IdentityLink i : identityLinks) {
                if (i.getGroupId() != null) {
                    if (i.getType().equals(IdentityLinkType.CANDIDATE)) {
                        groupCandidates.add(i.getGroupId());
                    }
                }
            }
        }
        return groupCandidates;
    }

    private List<IdentityLink> getIdentityLinks(String taskId) {
        return taskService.getIdentityLinksForTask(taskId);
    }
}
