package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CancelTaskUseCase;
import org.dxy.cases.port.in.command.RetryTaskUseCase;
import org.dxy.cases.port.in.command.StartTaskUseCase;
import org.dxy.domain.command.task.CancelTaskCommand;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.command.task.RetryTaskCommand;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.device.TaskResult;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v2/tasks")
public class TaskControllerV2 {

    private final StartTaskUseCase startTaskUseCase;
    private final CancelTaskUseCase cancelTaskUseCase;
    private final RetryTaskUseCase retryTaskUseCase;

    @PostMapping
    public R<TaskResult> createTask(@RequestBody CreateTaskRequest request) {
        try {
            CreateTaskCommand command = CreateTaskCommand.builder()
                    .taskId(request.getTaskId() != null ? TaskId.builder().value(request.getTaskId()).build() : null)
                    .taskType(TaskType.valueOf(request.getTaskType()))
                    .sourceDiscId(request.getSourceDiscId() != null ? DiscId.builder().value(request.getSourceDiscId()).build() : null)
                    .targetDriveId(request.getTargetDriveId() != null ? DriveId.builder().value(request.getTargetDriveId()).build() : null)
                    .build();
            return R.ok(startTaskUseCase.execute(command));
        } catch (Exception e) {
            log.error("create task failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/{taskId}/cancel")
    public R<TaskResult> cancelTask(@PathVariable Long taskId, @RequestParam(required = false) String reason) {
        try {
            CancelTaskCommand command = CancelTaskCommand.builder()
                    .taskId(TaskId.builder().value(taskId).build())
                    .reason(reason)
                    .build();
            return R.ok(cancelTaskUseCase.execute(command));
        } catch (Exception e) {
            log.error("cancel task failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/{taskId}/retry")
    public R<TaskResult> retryTask(@PathVariable Long taskId) {
        try {
            RetryTaskCommand command = RetryTaskCommand.builder()
                    .taskId(TaskId.builder().value(taskId).build())
                    .build();
            return R.ok(retryTaskUseCase.execute(command));
        } catch (Exception e) {
            log.error("retry task failed", e);
            return R.fail(e.getMessage());
        }
    }

    @lombok.Data
    public static class CreateTaskRequest {
        private Long taskId;
        private String taskType;
        private Long sourceDiscId;
        private Long targetDriveId;
    }
}
