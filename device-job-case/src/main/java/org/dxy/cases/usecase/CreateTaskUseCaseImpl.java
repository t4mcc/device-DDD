package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CreateTaskUseCase;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.TaskFactory;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.device.TaskResult;
import org.springframework.stereotype.Component;

/**
 * 创建任务：所有任务类型共用同一个入口。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateTaskUseCaseImpl implements CreateTaskUseCase {

    private final TaskRepository taskRepository;
    private final DeviceRepository deviceRepository;
    private final DriveRepository driveRepository;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;

    @Override
    public TaskResult create(CreateTaskCommand command) {
        if (command.taskType() == null) {
            throw new IllegalArgumentException("任务类型不能为空");
        }
        TaskId taskId = TaskId.builder().value(idGenerator.generateId()).build();
        Task task = createTask(taskId, command);
        return start(task, resolveHostDeviceId(command));
    }

    private Task createTask(TaskId taskId, CreateTaskCommand command) {
        TaskType taskType = command.taskType();
        if (taskType == TaskType.BURN) {
            return TaskFactory.createBurn(taskId, command.discId(), command.driveId());
        }
        if (taskType == TaskType.SCAN) {
            return TaskFactory.createScan(taskId, command.discId(), command.driveId());
        }
        if (taskType == TaskType.MIGRATE) {
            return TaskFactory.createMigrate(taskId, command.discId(), command.driveId());
        }
        if (taskType == TaskType.MOVE) {
            return TaskFactory.createMove(taskId, command.discId(), command.driveId());
        }
        if (taskType == TaskType.OPEN_MAGAZINE) {
            return TaskFactory.createOpenMagazine(taskId, command.deviceId(), command.magazineId());
        }
        if (taskType == TaskType.CLOSE_MAGAZINE) {
            return TaskFactory.createCloseMagazine(taskId, command.deviceId(), command.magazineId());
        }
        if (taskType == TaskType.PICK_DISC) {
            return TaskFactory.createPickDisc(taskId, command.deviceId(), command.discId());
        }
        if (taskType == TaskType.PLACE_DISC) {
            return TaskFactory.createPlaceDisc(taskId, command.deviceId(), command.discId(),
                    command.driveId(), command.targetLocation());
        }
        if (taskType == TaskType.EJECT_TRAY) {
            return TaskFactory.createEjectTray(taskId, command.deviceId(), command.driveId());
        }
        if (taskType == TaskType.RETRACT_TRAY) {
            return TaskFactory.createRetractTray(taskId, command.deviceId(), command.driveId());
        }
        if (taskType == TaskType.ROTATE_DRUM) {
            return TaskFactory.createRotateDrum(taskId, command.deviceId(), command.targetColumn());
        }
        if (taskType == TaskType.HOME_DRUM) {
            return TaskFactory.createHomeDrum(taskId, command.deviceId());
        }
        if (taskType == TaskType.MOVE_ROBOT_ARM) {
            return TaskFactory.createMoveRobotArm(taskId, command.deviceId(),
                    command.targetLayer(), command.targetSlot());
        }
        if (taskType == TaskType.HOME_ROBOT_ARM) {
            return TaskFactory.createHomeRobotArm(taskId, command.deviceId());
        }
        if (taskType == TaskType.CLEAR_ROBOT_FAULT) {
            return TaskFactory.createClearRobotFault(taskId, command.deviceId());
        }
        if (taskType == TaskType.CLEAR_DRIVE_FAULT) {
            return TaskFactory.createClearDriveFault(taskId, command.deviceId(), command.driveId());
        }
        throw new IllegalArgumentException("不支持的任务类型: " + taskType);
    }

    private DeviceId resolveHostDeviceId(CreateTaskCommand command) {
        if (command.deviceId() != null) {
            return command.deviceId();
        }
        if (command.driveId() == null) {
            throw new IllegalArgumentException("缺少设备ID或光驱ID，无法确定宿主设备");
        }
        Drive drive = driveRepository.getById(command.driveId());
        if (drive == null || drive.getDeviceId() == null) {
            throw new IllegalArgumentException("光驱不存在或未绑定设备: " + command.driveId().value());
        }
        return DeviceId.builder().value(drive.getDeviceId()).build();
    }

    private TaskResult start(Task task, DeviceId hostDeviceId) {
        Device device = deviceRepository.load(hostDeviceId);
        if (device == null || !device.canDispatch()) {
            throw new IllegalStateException("设备未激活，不能下发任务");
        }
        task.assignExecutor(hostDeviceId);
        taskRepository.save(task);
        for (DomainEvent event : task.pullEvents()) {
            eventBus.post(event);
        }
        Task finished = taskRepository.getById(task.getTaskId()).orElse(task);
        log.info("[CreateTask] task created | taskId={}, taskType={}, status={}",
                task.getTaskId().value(), task.getTaskType(), finished.getStatus());
        return TaskResult.builder()
                .taskId(task.getTaskId().value())
                .taskType(task.getTaskType().name())
                .status(finished.getStatus().name())
                .errorCode(finished.getErrorCode())
                .errorReason(finished.getErrorReason())
                .build();
    }
}
