package org.dxy.cases.process.device;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CloseMagazineUseCase;
import org.dxy.cases.port.in.command.EjectTrayUseCase;
import org.dxy.cases.port.in.command.OpenMagazineUseCase;
import org.dxy.cases.port.in.command.PickDiscManualUseCase;
import org.dxy.cases.port.in.command.PlaceDiscManualUseCase;
import org.dxy.cases.port.in.command.RetractTrayUseCase;
import org.dxy.domain.command.drive.EjectTrayCommand;
import org.dxy.domain.command.drive.RetractTrayCommand;
import org.dxy.domain.command.magazine.CloseMagazineCommand;
import org.dxy.domain.command.magazine.OpenMagazineCommand;
import org.dxy.domain.command.robot.PickDiscManualCommand;
import org.dxy.domain.command.robot.PlaceDiscManualCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.CloseMagazineSpec;
import org.dxy.domain.model.aggregate.spec.EjectTraySpec;
import org.dxy.domain.model.aggregate.spec.OpenMagazineSpec;
import org.dxy.domain.model.aggregate.spec.PickDiscSpec;
import org.dxy.domain.model.aggregate.spec.PlaceDiscSpec;
import org.dxy.domain.model.aggregate.spec.RetractTraySpec;
import org.dxy.domain.model.aggregate.spec.TaskSpec;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.LocationType;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceActionTaskHandler {

    private final TaskRepository taskRepository;
    private final DeviceRepository deviceRepository;
    private final DiscRepository discRepository;
    private final MagazineRepository magazineRepository;
    private final OpenMagazineUseCase openMagazineUseCase;
    private final CloseMagazineUseCase closeMagazineUseCase;
    private final PickDiscManualUseCase pickDiscManualUseCase;
    private final PlaceDiscManualUseCase placeDiscManualUseCase;
    private final EjectTrayUseCase ejectTrayUseCase;
    private final RetractTrayUseCase retractTrayUseCase;
    private final EventBus eventBus;

    public void handle(TaskId taskId) {
        Task task = taskRepository.getById(taskId).orElse(null);
        if (task == null) {
            return;
        }
        if (task.getSpec() == null || task.getDeviceId() == null) {
            failTask(task, "INVALID_DEVICE_ACTION", "任务缺少 spec 或设备ID");
            return;
        }
        Device device = deviceRepository.load(task.getDeviceId());
        if (device == null) {
            failTask(task, "DEVICE_NOT_FOUND", "设备不存在: " + task.getDeviceId().value());
            return;
        }

        device.acquireLock(taskId);
        if (!device.isLockedBy(taskId)) {
            device.pullEvents();
            failTask(task, "DEVICE_LOCK_REJECTED", "设备执行权已被其他任务占用");
            return;
        }
        save(device);

        DeviceResult result;
        try {
            result = execute(task);
        } catch (RuntimeException e) {
            log.error("[DeviceActionTask] 执行异常 | taskId={}, taskType={}", taskId.value(), task.getTaskType(), e);
            result = DeviceResult.fail("DEVICE_ACTION_FAILED", e.getMessage());
        }

        if (result != null && result.isSuccess()) {
            task.complete("SUCCESS");
        } else {
            String code = result != null && result.getErrorCode() != null
                    ? result.getErrorCode() : "DEVICE_ACTION_FAILED";
            String message = result != null && result.getMessage() != null
                    ? result.getMessage() : "设备动作执行失败";
            task.fail(code, message);
        }
        taskRepository.update(task);
        // 先释放执行权再发完成事件，避免下一个任务被完成事件同步调度时抢锁失败
        releaseLock(task);
        postTaskEvents(task);
    }

    private DeviceResult execute(Task task) {
        TaskSpec spec = task.getSpec();
        TaskId taskId = task.getTaskId();
        if (spec instanceof OpenMagazineSpec s) {
            return openMagazineUseCase.execute(OpenMagazineCommand.builder()
                    .taskId(taskId).magazineId(s.magazineId()).build());
        }
        if (spec instanceof CloseMagazineSpec s) {
            return closeMagazineUseCase.execute(CloseMagazineCommand.builder()
                    .taskId(taskId).magazineId(s.magazineId()).build());
        }
        if (spec instanceof EjectTraySpec s) {
            return ejectTrayUseCase.execute(EjectTrayCommand.builder()
                    .taskId(taskId).driveId(s.driveId()).build());
        }
        if (spec instanceof RetractTraySpec s) {
            return retractTrayUseCase.execute(RetractTrayCommand.builder()
                    .taskId(taskId).driveId(s.driveId()).build());
        }
        if (spec instanceof PickDiscSpec s) {
            return pickDisc(task, s);
        }
        if (spec instanceof PlaceDiscSpec s) {
            return placeDisc(task, s);
        }
        return DeviceResult.fail("INVALID_DEVICE_ACTION", "不支持的任务类型: " + task.getTaskType());
    }

    private DeviceResult pickDisc(Task task, PickDiscSpec spec) {
        Disc disc = discRepository.getById(spec.discId());
        if (disc == null) {
            return DeviceResult.fail("DISC_NOT_FOUND", "光盘不存在: " + spec.discId().value());
        }
        if (!(disc.getCurrentLocation() instanceof DiscLocation.InMagazineSlot slot)) {
            return DeviceResult.fail("INVALID_SOURCE", "光盘不在盘匣槽位: " + disc.getCurrentLocation());
        }
        Magazine magazine = magazineRepository.getById(slot.magazineId());
        if (magazine == null) {
            return DeviceResult.fail("MAGAZINE_NOT_FOUND", "源盘匣不存在: " + slot.magazineId().value());
        }
        DiscPosition position = magazine.toPosition(slot.slotIndex());
        return pickDiscManualUseCase.execute(PickDiscManualCommand.builder()
                .deviceId(task.getDeviceId())
                .taskId(task.getTaskId())
                .column(position.column() + 1)
                .layer(position.layer() + 1)
                .slot(position.slot() + 1)
                .discIndex(position.discIndex() + 1)
                .build());
    }

    private DeviceResult placeDisc(Task task, PlaceDiscSpec spec) {
        boolean toDrive = spec.driveId() != null;
        return placeDiscManualUseCase.execute(PlaceDiscManualCommand.builder()
                .deviceId(task.getDeviceId())
                .taskId(task.getTaskId())
                .targetType(toDrive ? LocationType.DRIVE : LocationType.SLOT)
                .targetRef(toDrive ? spec.driveId().value() : null)
                .build());
    }

    private void releaseLock(Task task) {
        Device latest = deviceRepository.load(task.getDeviceId());
        if (latest == null) {
            return;
        }
        latest.releaseLock(task.getTaskId());
        save(latest);
    }

    private void failTask(Task task, String code, String reason) {
        task.fail(code, reason);
        taskRepository.update(task);
        postTaskEvents(task);
    }

    private void postTaskEvents(Task task) {
        for (DomainEvent event : task.pullEvents()) {
            eventBus.post(event);
        }
    }

    private void save(Device device) {
        deviceRepository.save(device);
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }
    }
}
