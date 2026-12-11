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
package org.activiti.api.task.model.results;

import org.activiti.api.task.model.Task;

public class TaskAssignmentResult {

    public enum Status {
        SUCCESS,
        FAILED,
    }

    public enum ErrorType {
        NOT_FOUND,
        INVALID_ARGUMENT,
        INVALID_STATE,
        UNEXPECTED,
    }

    private String taskId;
    private Status status;
    private Task task;
    private ErrorType errorType;
    private String errorMessage;

    public TaskAssignmentResult() {}

    public static TaskAssignmentResult success(String taskId, Task task) {
        TaskAssignmentResult result = new TaskAssignmentResult();
        result.setTaskId(taskId);
        result.setStatus(Status.SUCCESS);
        result.setTask(task);
        return result;
    }

    public static TaskAssignmentResult failure(String taskId, ErrorType errorType, String errorMessage) {
        TaskAssignmentResult result = new TaskAssignmentResult();
        result.setTaskId(taskId);
        result.setStatus(Status.FAILED);
        result.setErrorType(errorType);
        result.setErrorMessage(errorMessage);
        return result;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public Task getTask() {
        return task;
    }

    public void setTask(Task task) {
        this.task = task;
    }

    public ErrorType getErrorType() {
        return errorType;
    }

    public void setErrorType(ErrorType errorType) {
        this.errorType = errorType;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
