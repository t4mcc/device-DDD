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
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.command.drive.EjectTrayCommand;
import org.dxy.domain.command.drive.RetractTrayCommand;
import org.dxy.domain.command.magazine.CloseMagazineCommand;
import org.dxy.domain.command.magazine.OpenMagazineCommand;
import org.dxy.domain.command.robot.PickDiscManualCommand;
import org.dxy.domain.command.robot.PlaceDiscManualCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.CloseMagazineSpec;
import org.dxy.domain.model.aggregate.spec.EjectTraySpec;
import org.dxy.domain.model.aggregate.spec.InitializeSlotSpec;
import org.dxy.domain.model.aggregate.spec.OpenMagazineSpec;
import org.dxy.domain.model.aggregate.spec.PickDiscSpec;
import org.dxy.domain.model.aggregate.spec.PlaceDiscSpec;
import org.dxy.domain.model.aggregate.spec.RetractTraySpec;
import org.dxy.domain.model.aggregate.spec.TaskSpec;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.cases.support.TaskDeviceResolver;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceActionTaskHandler {
    private final TaskDeviceResolver deviceResolver;

    private final TaskRepository taskRepository;
    private final DiscRepository discRepository;
    private final MagazineRepository magazineRepository;
    private final OpenMagazineUseCase openMagazineUseCase;
    private final CloseMagazineUseCase closeMagazineUseCase;
    private final PickDiscManualUseCase pickDiscManualUseCase;
    private final PlaceDiscManualUseCase placeDiscManualUseCase;
    private final EjectTrayUseCase ejectTrayUseCase;
    private final RetractTrayUseCase retractTrayUseCase;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    public void handle(TaskId taskId) {
        Task task = taskRepository.getById(taskId);
        if (task == null) {
            return;
        }
        if (task.getSpec() == null || deviceResolver.resolve(task) == null) {
            failTask(task, "INVALID_DEVICE_ACTION", "任务缺少 spec 或设备ID");
            return;
        }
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
        if (spec instanceof InitializeSlotSpec s) {
            return deviceExecution.initializeSlot(s.magazineId(), s.slotIndex());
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
        DiscLocation.InMagazineSlot slot;
        try {
            slot = disc.requireMagazineLocation();
        } catch (IllegalStateException e) {
            return DeviceResult.fail("INVALID_SOURCE", e.getMessage());
        }
        Magazine magazine = magazineRepository.getById(slot.magazineId());
        if (magazine == null) {
            return DeviceResult.fail("MAGAZINE_NOT_FOUND", "源盘匣不存在: " + slot.magazineId().value());
        }
        DiscPosition position = magazine.toPosition(slot.discSlot());
        return pickDiscManualUseCase.execute(PickDiscManualCommand.builder()
                .deviceId(deviceResolver.resolve(task))
                .taskId(task.getTaskId())
                .column(position.column())
                .layer(position.layer())
                .magazineSlot(position.magazineSlot())
                .discSlot(position.discSlot())
                .build());
    }

    private DeviceResult placeDisc(Task task, PlaceDiscSpec spec) {
        boolean toDrive = spec.driveId() != null;
        return placeDiscManualUseCase.execute(PlaceDiscManualCommand.builder()
                .deviceId(deviceResolver.resolve(task))
                .taskId(task.getTaskId())
                .targetType(toDrive ? LocationType.DRIVE : LocationType.SLOT)
                .targetRef(toDrive ? spec.driveId().value() : null)
                .build());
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

}
