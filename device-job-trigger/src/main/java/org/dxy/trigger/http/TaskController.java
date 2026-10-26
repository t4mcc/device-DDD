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
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.device.TaskResult;
import org.dxy.type.dto.task.AcknowledgeAlarmRequest;
import org.dxy.type.dto.task.CancelTaskRequest;
import org.dxy.type.dto.task.CreateTaskRequest;
import org.dxy.type.dto.task.DeviceActionTaskRequest;
import org.dxy.type.dto.task.MoveTaskRequest;
import org.dxy.type.dto.task.RecoverDiscRequest;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;

/**
 * 任务接口：所有任务类型共用创建入口。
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
            return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                    .taskId(toTaskId(request.taskId()))
                    .taskType(TaskType.BURN)
                    .discId(toDiscId(request.discId()))
                    .driveId(toDriveId(request.targetDriveId()))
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
            return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                    .taskId(toTaskId(request.taskId()))
                    .taskType(TaskType.SCAN)
                    .discId(toDiscId(request.discId()))
                    .driveId(toDriveId(request.targetDriveId()))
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
            return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                    .taskId(toTaskId(request.taskId()))
                    .taskType(TaskType.MIGRATE)
                    .discId(toDiscId(request.discId()))
                    .driveId(toDriveId(request.targetDriveId()))
                    .build()));
        } catch (Exception e) {
            log.error("create migrate task failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/move")
    public R<TaskResult> createMove(@RequestBody MoveTaskRequest request) {
        log.info("[创建装盘任务] 请求={}", request);
        if (request.discId() == null || request.targetDriveId() == null) {
            return R.fail("光盘ID与目标光驱ID不能为空");
        }
        try {
            return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                    .taskType(TaskType.MOVE)
                    .discId(DiscId.builder().value(request.discId()).build())
                    .driveId(toDriveId(request.targetDriveId()))
                    .build()));
        } catch (Exception e) {
            log.error("create move task failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/device-action")
    public R<TaskResult> createDeviceAction(@RequestBody DeviceActionTaskRequest request) {
        log.info("[创建单步设备动作任务] 请求={}", request);
        try {
            validateDeviceAction(request);
            return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                    .taskType(request.taskType())
                    .deviceId(toDeviceId(request.deviceId()))
                    .magazineId(toMagazineId(request.magazineId()))
                    .discId(toDiscId(request.discId()))
                    .driveId(toDriveId(request.driveId()))
                    .targetLocation(toPosition(request.targetColumn(), request.targetLayer(),
                            request.targetSlot(), request.targetDiscIndex()))
                    .build()));
        } catch (Exception e) {
            log.error("create device action task failed", e);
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

    private void validateDeviceAction(DeviceActionTaskRequest request) {
        if (request.taskType() == null) {
            throw new IllegalArgumentException("任务类型不能为空");
        }
        if (request.deviceId() == null) {
            throw new IllegalArgumentException("设备ID不能为空");
        }
        TaskType taskType = request.taskType();
        if (taskType == TaskType.OPEN_MAGAZINE || taskType == TaskType.CLOSE_MAGAZINE) {
            if (request.magazineId() == null) {
                throw new IllegalArgumentException("盘匣动作必须指定盘匣ID");
            }
            return;
        }
        if (taskType == TaskType.PICK_DISC) {
            if (request.discId() == null) {
                throw new IllegalArgumentException("取盘动作必须指定光盘ID");
            }
            return;
        }
        if (taskType == TaskType.PLACE_DISC) {
            if (request.discId() == null) {
                throw new IllegalArgumentException("放盘动作必须指定光盘ID");
            }
            if (request.driveId() == null
                    && toPosition(request.targetColumn(), request.targetLayer(),
                    request.targetSlot(), request.targetDiscIndex()) == null) {
                throw new IllegalArgumentException("放盘动作必须指定光驱ID或目标槽位");
            }
            return;
        }
        if (taskType == TaskType.EJECT_TRAY || taskType == TaskType.RETRACT_TRAY) {
            if (request.driveId() == null) {
                throw new IllegalArgumentException("光驱动作必须指定光驱ID");
            }
            return;
        }
        throw new IllegalArgumentException("不支持的任务类型: " + taskType);
    }

    private TaskId toTaskId(Long taskId) {
        return taskId == null ? null : TaskId.builder().value(taskId).build();
    }

    private DeviceId toDeviceId(Long deviceId) {
        return deviceId == null ? null : DeviceId.builder().value(deviceId).build();
    }

    private MagazineId toMagazineId(Long magazineId) {
        return magazineId == null ? null : MagazineId.builder().value(magazineId).build();
    }

    private DiscId toDiscId(Long discId) {
        return discId == null ? null : DiscId.builder().value(discId).build();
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
