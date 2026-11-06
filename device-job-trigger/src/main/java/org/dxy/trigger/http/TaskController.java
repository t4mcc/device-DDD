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
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.type.dto.device.TaskResult;
import org.dxy.type.dto.task.AcknowledgeAlarmRequest;
import org.dxy.type.dto.task.BurnTaskRequest;
import org.dxy.type.dto.task.CancelTaskRequest;
import org.dxy.type.dto.task.CleanTaskRequest;
import org.dxy.type.dto.task.ClearDriveFaultTaskRequest;
import org.dxy.type.dto.task.ClearRobotFaultTaskRequest;
import org.dxy.type.dto.task.CloseMagazineTaskRequest;
import org.dxy.type.dto.task.EjectTrayTaskRequest;
import org.dxy.type.dto.task.HomeDrumTaskRequest;
import org.dxy.type.dto.task.HomeRobotArmTaskRequest;
import org.dxy.type.dto.task.MigrateTaskRequest;
import org.dxy.type.dto.task.MoveRobotArmTaskRequest;
import org.dxy.type.dto.task.MoveTaskRequest;
import org.dxy.type.dto.task.ReturnDriveDiscTaskRequest;
import org.dxy.type.dto.task.OpenMagazineTaskRequest;
import org.dxy.type.dto.task.PickDiscTaskRequest;
import org.dxy.type.dto.task.PlaceDiscTaskRequest;
import org.dxy.type.dto.task.RecoverDiscRequest;
import org.dxy.type.dto.task.RetractTrayTaskRequest;
import org.dxy.type.dto.task.RotateDrumTaskRequest;
import org.dxy.type.dto.task.ScanTaskRequest;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

/**
 * 对外任务接口：每种任务一个请求类型和入口。
 * <p>只接受资源 ID，不暴露设备物理坐标；物理坐标由后端按 ID 查库后交给设备执行层。</p>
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

    /** 创建刻录任务。 */
    @PostMapping("/burn")
    public R<TaskResult> createBurn(@RequestBody BurnTaskRequest request) {
        log.info("[创建刻录任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.BURN)
                .discId(toDiscId(request.discId()))
                .driveId(toDriveId(request.targetDriveId()))
                .requestId(requestId())
                .build()));
    }

    /** 创建扫描任务。 */
    @PostMapping("/scan")
    public R<TaskResult> createScan(@RequestBody ScanTaskRequest request) {
        log.info("[创建扫描任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.SCAN)
                .discId(toDiscId(request.discId()))
                .driveId(toDriveId(request.targetDriveId()))

                .requestId(requestId())
                .build()));
    }

    /** 创建回迁任务。 */
    @PostMapping("/migrate")
    public R<TaskResult> createMigrate(@RequestBody MigrateTaskRequest request) {
        log.info("[创建回迁任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.MIGRATE)
                .discId(toDiscId(request.discId()))
                .driveId(toDriveId(request.targetDriveId()))

                .requestId(requestId())
                .build()));
    }

    /** 创建移盘任务。 */
    /** 创建清理任务：删除对象存储文件 */
    @PostMapping("/file/clean")
    public R<TaskResult> createClean(@RequestBody CleanTaskRequest request) {
        log.info("[创建清理任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.CLEAN)
                .fileIds(toFileIds(request.fileIds()))
                .requestId(requestId())
                .build()));
    }

    @PostMapping("/move")
    public R<TaskResult> createMove(@RequestBody MoveTaskRequest request) {
        log.info("[创建移盘任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.MOVE)
                .discId(toDiscId(request.discId()))
                .driveId(toDriveId(request.targetDriveId()))

                .requestId(requestId())
                .build()));
    }

    /** 创建拉开盘匣任务。 */
    /** 光驱一键还盘：将光驱内光盘还回其原盘匣槽位。 */
    @PostMapping("/drive/return")
    public R<TaskResult> returnDriveDisc(@RequestBody ReturnDriveDiscTaskRequest request) {
        log.info("[创建光驱还盘任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.MOVE)
                .driveId(toDriveId(request.driveId()))
                .requestId(requestId())
                .build()));
    }

    @PostMapping("/magazine/open")
    public R<TaskResult> openMagazine(@RequestBody OpenMagazineTaskRequest request) {
        log.info("[创建拉开盘匣任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.OPEN_MAGAZINE)
                .deviceId(toDeviceId(request.deviceId()))
                .magazineId(toMagazineId(request.magazineId()))

                .requestId(requestId())
                .build()));
    }

    /** 创建关闭盘匣任务。 */
    @PostMapping("/magazine/close")
    public R<TaskResult> closeMagazine(@RequestBody CloseMagazineTaskRequest request) {
        log.info("[创建关闭盘匣任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.CLOSE_MAGAZINE)
                .deviceId(toDeviceId(request.deviceId()))
                .magazineId(toMagazineId(request.magazineId()))

                .requestId(requestId())
                .build()));
    }

    /** 创建机械手取盘任务。 */
    @PostMapping("/disc/pick")
    public R<TaskResult> pickDisc(@RequestBody PickDiscTaskRequest request) {
        log.info("[创建取盘任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.PICK_DISC)
                .deviceId(toDeviceId(request.deviceId()))
                .discId(toDiscId(request.discId()))

                .requestId(requestId())
                .build()));
    }

    /** 创建机械手放盘任务。 */
    @PostMapping("/disc/place")
    public R<TaskResult> placeDisc(@RequestBody PlaceDiscTaskRequest request) {
        log.info("[创建放盘任务] 请求={}", request);
        // driveId 为空：按光盘原位归还；非空：交盘到目标光驱
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.PLACE_DISC)
                .deviceId(toDeviceId(request.deviceId()))
                .discId(toDiscId(request.discId()))
                .driveId(toDriveId(request.driveId()))

                .requestId(requestId())
                .build()));
    }

    /** 创建弹出光驱抽片任务。 */
    @PostMapping("/drive/eject")
    public R<TaskResult> ejectTray(@RequestBody EjectTrayTaskRequest request) {
        log.info("[创建弹出抽片任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.EJECT_TRAY)
                .deviceId(toDeviceId(request.deviceId()))
                .driveId(toDriveId(request.driveId()))

                .requestId(requestId())
                .build()));
    }

    /** 创建收回光驱抽片任务。 */
    @PostMapping("/drive/retract")
    public R<TaskResult> retractTray(@RequestBody RetractTrayTaskRequest request) {
        log.info("[创建收回抽片任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.RETRACT_TRAY)
                .deviceId(toDeviceId(request.deviceId()))
                .driveId(toDriveId(request.driveId()))

                .requestId(requestId())
                .build()));
    }

    /** 创建转筒旋转任务。 */
    @PostMapping("/drum/rotate")
    public R<TaskResult> rotateDrum(@RequestBody RotateDrumTaskRequest request) {
        log.info("[创建转筒旋转任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.ROTATE_DRUM)
                .deviceId(toDeviceId(request.deviceId()))
                .targetColumn(request.column())

                .requestId(requestId())
                .build()));
    }

    /** 创建转筒归位任务。 */
    @PostMapping("/drum/home")
    public R<TaskResult> homeDrum(@RequestBody HomeDrumTaskRequest request) {
        log.info("[创建转筒归位任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.HOME_DRUM)
                .deviceId(toDeviceId(request.deviceId()))

                .requestId(requestId())
                .build()));
    }

    /** 创建机械手移动任务。 */
    @PostMapping("/robot/move")
    public R<TaskResult> moveRobotArm(@RequestBody MoveRobotArmTaskRequest request) {
        log.info("[创建机械手移动任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.MOVE_ROBOT_ARM)
                .deviceId(toDeviceId(request.deviceId()))
                .targetLayer(request.layer())
                .targetSlot(request.slot())

                .requestId(requestId())
                .build()));
    }

    /** 创建机械手归位任务。 */
    @PostMapping("/robot/home")
    public R<TaskResult> homeRobotArm(@RequestBody HomeRobotArmTaskRequest request) {
        log.info("[创建机械手归位任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.HOME_ROBOT_ARM)
                .deviceId(toDeviceId(request.deviceId()))

                .requestId(requestId())
                .build()));
    }

    /** 创建清除机械手故障任务。 */
    @PostMapping("/robot/clear-fault")
    public R<TaskResult> clearRobotFault(@RequestBody ClearRobotFaultTaskRequest request) {
        log.info("[创建清除机械手故障任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.CLEAR_ROBOT_FAULT)
                .deviceId(toDeviceId(request.deviceId()))

                .requestId(requestId())
                .build()));
    }

    /** 创建清除光驱故障任务。 */
    @PostMapping("/drive/clear-fault")
    public R<TaskResult> clearDriveFault(@RequestBody ClearDriveFaultTaskRequest request) {
        log.info("[创建清除光驱故障任务] 请求={}", request);
        return R.ok(createTaskUseCase.create(CreateTaskCommand.builder()
                .taskType(TaskType.CLEAR_DRIVE_FAULT)
                .deviceId(toDeviceId(request.deviceId()))
                .driveId(toDriveId(request.driveId()))

                .requestId(requestId())
                .build()));
    }

    /** 取消任务。 */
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

    /** 恢复异常光盘。 */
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

    /** 确认告警。 */
    @PostMapping("/alarm/ack")
    public R<Void> acknowledgeAlarm(@RequestBody AcknowledgeAlarmRequest request) {
        log.info("[确认告警] 请求={}", request);
        acknowledgeAlarmUseCase.execute(AcknowledgeAlarmCommand.builder()
                .alarmId(request.alarmId())
                .operatorId(request.operatorId())
                .build());
        return R.ok();
    }

    /** 创建任务异常统一返回 R.fail。 */
    @ExceptionHandler(Exception.class)
    public R<Void> handleCreateException(Exception e) {
        log.error("create task failed", e);
        return R.fail(e.getMessage());
    }

    private String requestId() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes != null ? attributes.getRequest().getHeader("Idempotency-Key") : null;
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

    private List<FileId> toFileIds(List<Long> fileIds) {
        if (fileIds == null) {
            return null;
        }
        return fileIds.stream()
                .map(id -> FileId.builder().value(id).build())
                .toList();
    }

    private DiscPosition toPosition(Integer column, Integer layer, Integer slot, Integer discIndex) {
        if (column == null || layer == null || slot == null || discIndex == null) {
            return null;
        }
        return new DiscPosition(column, layer, slot, discIndex);
    }
}
