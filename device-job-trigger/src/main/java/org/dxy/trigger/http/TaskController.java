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
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.dto.device.TaskResult;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;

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

    @PostMapping("/{taskId}/cancel")
    public R<Void> cancel(@PathVariable Long taskId, @RequestParam(required = false) String reason) {
        try {
            cancelTaskUseCase.execute(CancelTaskCommand.builder()
                    .taskId(toTaskId(taskId))
                    .reason(reason)
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("cancel task failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/discs/{discId}/recover")
    public R<Void> recoverDisc(@PathVariable Long discId, @RequestBody RecoverDiscRequest request) {
        try {
            recoverDiscUseCase.execute(RecoverDiscCommand.builder()
                    .discId(org.dxy.domain.model.vo.id.DiscId.builder().value(discId).build())
                    .newLocation(toPosition(request.column(), request.layer(), request.slot(), request.discIndex()))
                    .handler(request.handler())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("recover disc failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/alarms/{alarmId}/ack")
    public R<Void> acknowledgeAlarm(@PathVariable Long alarmId, @RequestParam(required = false) Long operatorId) {
        acknowledgeAlarmUseCase.execute(AcknowledgeAlarmCommand.builder()
                .alarmId(alarmId)
                .operatorId(operatorId)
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

    public record CreateTaskRequest(Long taskId, String businessSource, Long targetDriveId) {
    }

    public record MoveTaskRequest(Long taskId, String businessSource,
                                  Integer sourceColumn, Integer sourceLayer, Integer sourceSlot, Integer sourceDiscIndex,
                                  Integer targetColumn, Integer targetLayer, Integer targetSlot, Integer targetDiscIndex) {
    }

    public record RecoverDiscRequest(Integer column, Integer layer, Integer slot, Integer discIndex, String handler) {
    }
}
