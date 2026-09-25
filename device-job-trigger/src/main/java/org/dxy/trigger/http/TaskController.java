package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.AcknowledgeAlarmUseCase;
import org.dxy.cases.port.in.command.CancelTaskUseCase;
import org.dxy.cases.port.in.command.CreateTaskUseCase;
import org.dxy.cases.port.in.command.RecoverDiscUseCase;
import org.dxy.domain.command.alarm.AcknowledgeAlarmCommand;
import org.dxy.domain.command.disc.RecoverDiscCommand;
import org.dxy.domain.command.task.CancelTaskCommand;
import org.dxy.domain.command.task.CreateBurnTaskCommand;
import org.dxy.domain.command.task.CreateMigrateTaskCommand;
import org.dxy.domain.command.task.CreateMoveTaskCommand;
import org.dxy.domain.command.task.CreateScanTaskCommand;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.dto.device.TaskResult;
import org.dxy.type.dto.task.AcknowledgeAlarmRequest;
import org.dxy.type.dto.task.CancelTaskRequest;
import org.dxy.type.dto.task.CreateTaskRequest;
import org.dxy.type.dto.task.MoveTaskRequest;
import org.dxy.type.dto.task.RecoverDiscRequest;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;

/**
 * 任务相关接口。
 * <p>统一以 {@code @RequestBody} 接收请求；request DTO 位于 device-job-type 模块。</p>
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tasks")
public class TaskController {

    private final CreateTaskUseCase createTaskUseCase;
    private final CancelTaskUseCase cancelTaskUseCase;
    private final RecoverDiscUseCase recoverDiscUseCase;
    private final AcknowledgeAlarmUseCase acknowledgeAlarmUseCase;

    @PostMapping("/burn")
    public R<TaskResult> createBurn(@RequestBody CreateTaskRequest request) {
        log.info("[创建刻录任务] 请求={}", request);
        try {
            return R.ok(createTaskUseCase.createBurn(CreateBurnTaskCommand.builder()
                    .taskId(toTaskId(request.taskId()))
                    .businessSource(request.businessSource())
                    .targetDriveId(toDriveId(request.targetDriveId()))
                    .build()));
        } catch (Exception e) {
            log.error("create burn task failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/scan")
    public R<TaskResult> createScan(@RequestBody CreateTaskRequest request) {
        log.info("[创建扫描任务] 请求={}", request);
        try {
            return R.ok(createTaskUseCase.createScan(CreateScanTaskCommand.builder()
                    .taskId(toTaskId(request.taskId()))
                    .businessSource(request.businessSource())
                    .targetDriveId(toDriveId(request.targetDriveId()))
                    .build()));
        } catch (Exception e) {
            log.error("create scan task failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/migrate")
    public R<TaskResult> createMigrate(@RequestBody CreateTaskRequest request) {
        log.info("[创建回迁任务] 请求={}", request);
        try {
            return R.ok(createTaskUseCase.createMigrate(CreateMigrateTaskCommand.builder()
                    .taskId(toTaskId(request.taskId()))
                    .businessSource(request.businessSource())
                    .targetDriveId(toDriveId(request.targetDriveId()))
                    .build()));
        } catch (Exception e) {
            log.error("create migrate task failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/move")
    public R<TaskResult> createMove(@RequestBody MoveTaskRequest request) {
        log.info("[创建移动任务] 请求={}", request);
        try {
            return R.ok(createTaskUseCase.createMove(CreateMoveTaskCommand.builder()
                    .taskId(toTaskId(request.taskId()))
                    .businessSource(request.businessSource())
                    .sourceLocation(toPosition(request.sourceColumn(), request.sourceLayer(), request.sourceSlot(), request.sourceDiscIndex()))
                    .targetLocation(toPosition(request.targetColumn(), request.targetLayer(), request.targetSlot(), request.targetDiscIndex()))
                    .build()));
        } catch (Exception e) {
            log.error("create move task failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/cancel")
    public R<Void> cancel(@RequestBody CancelTaskRequest request) {
        log.info("[取消任务] 请求={}", request);
        try {
            cancelTaskUseCase.execute(CancelTaskCommand.builder()
                    .taskId(toTaskId(request.taskId()))
                    .reason(request.reason())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("cancel task failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/disc/recover")
    public R<Void> recoverDisc(@RequestBody RecoverDiscRequest request) {
        log.info("[恢复异常光盘] 请求={}", request);
        try {
            recoverDiscUseCase.execute(RecoverDiscCommand.builder()
                    .discId(DiscId.builder().value(request.discId()).build())
                    .newLocation(toPosition(request.column(), request.layer(), request.slot(), request.discIndex()))
                    .handler(request.handler())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("recover disc failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/alarm/ack")
    public R<Void> acknowledgeAlarm(@RequestBody AcknowledgeAlarmRequest request) {
        log.info("[确认告警] 请求={}", request);
        acknowledgeAlarmUseCase.execute(AcknowledgeAlarmCommand.builder()
                .alarmId(request.alarmId())
                .operatorId(request.operatorId())
                .build());
        return R.ok();
    }

    private TaskId toTaskId(Long taskId) {
        return taskId == null ? null : TaskId.builder().value(taskId).build();
    }

    private DriveId toDriveId(Long driveId) {
        return driveId == null ? null : DriveId.builder().value(driveId).build();
    }

    private DiscPosition toPosition(Integer column, Integer layer, Integer slot, Integer discIndex) {
        if (column == null || layer == null || slot == null || discIndex == null) {
            return null;
        }
        return DiscPosition.builder().column(column).layer(layer).slot(slot).discIndex(discIndex).build();
    }
}
