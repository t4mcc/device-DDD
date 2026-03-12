package org.dxy.application.service.cmd;

import lombok.RequiredArgsConstructor;
import org.dxy.api.dto.task.*;
import org.dxy.application.handler.task.*;
import org.dxy.domain.command.task.*;
import org.dxy.type.constant.TaskType;
import org.dxy.domain.model.vo.id.ResourceId;
import org.dxy.domain.model.vo.TaskId;
import org.springframework.stereotype.Service;

/**
 * @description 任务应用服务
 * @author dxy
 * @createTime 2026/1/25 22:40
 */
@Service
@RequiredArgsConstructor
public class TaskCommandService {
    private final CreateTaskCommandHandler createTaskHandler;
    private final ScheduleTaskCommandHandler scheduleTaskHandler;
    private final AssignTaskCommandHandler assignTaskHandler;
    private final StartTaskCommandHandler startTaskHandler;
    private final FinishTaskCommandHandler finishTaskHandler;
    private final FailTaskCommandHandler failTaskHandler;
    private final RequestTaskRetryCommandHandler retryTaskHandler;
    private final CancelTaskCommandHandler cancelTaskHandler;

    public void createTask(CreateTaskDto dto) {
        CreateTaskCommand cmd = CreateTaskCommand.builder()
                .taskName(dto.getTaskName())
                .taskDescription(dto.getTaskDescription())
                .taskType(TaskType.of(dto.getTaskType()))
                .build();
        createTaskHandler.handle(cmd);
    }

    public void scheduleTask(ScheduleTaskDto dto) {
        ScheduleTaskCommand cmd = ScheduleTaskCommand.builder()
                .taskId(TaskId.of(dto.getTaskId()))
                .priority(dto.getPriority())
                .build();
        scheduleTaskHandler.handle(cmd);
    }

    public void assignTask(AssignTaskDto dto) {
        AssignTaskCommand cmd = AssignTaskCommand.builder()
                .taskId(TaskId.of(dto.getTaskId()))
                .resourceId(ResourceId.of(dto.getResourceId()))
                .build();
        assignTaskHandler.handle(cmd);
    }

    public void startTask(StartTaskDto dto) {
        StartTaskCommand cmd = StartTaskCommand.builder()
                .taskId(TaskId.of(dto.getTaskId()))
                .build();
        startTaskHandler.handle(cmd);
    }

    public void finishTask(FinishTaskDto dto) {
        FinishTaskCommand cmd = FinishTaskCommand.builder()
                .taskId(TaskId.of(dto.getTaskId()))
                .result(dto.getResult())
                .build();
        finishTaskHandler.handle(cmd);
    }

    public void failTask(FailTaskDto dto) {
        FailTaskCommand cmd = FailTaskCommand.builder()
                .taskId(TaskId.of(dto.getTaskId()))
                .errorMessage(dto.getErrorMessage())
                .errorCode(dto.getErrorCode())
                .build();
        failTaskHandler.handle(cmd);
    }

    public void retryTask(RetryTaskDto dto) {
        RequestTaskRetryCommand cmd = RequestTaskRetryCommand.builder()
                .taskId(TaskId.of(dto.getTaskId()))
                .retryReason(dto.getRetryReason())
                .maxRetryCount(dto.getMaxRetryCount())
                .build();
        retryTaskHandler.handle(cmd);
    }

    public void cancelTask(CancelTaskDto dto) {
        CancelTaskCommand cmd = CancelTaskCommand.builder()
                .taskId(TaskId.of(dto.getTaskId()))
                .cancelReason(dto.getCancelReason())
                .build();
        cancelTaskHandler.handle(cmd);
    }
}
