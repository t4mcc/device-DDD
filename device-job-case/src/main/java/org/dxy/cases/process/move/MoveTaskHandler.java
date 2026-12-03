package org.dxy.cases.process.move;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.cases.support.TransactionRunner;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.MoveSpec;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.service.DiscMoveContext;
import org.dxy.domain.service.DiscMoveResult;
import org.dxy.domain.service.DiscMoveDomainService;
import org.dxy.cases.support.TaskDeviceResolver;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * MOVE 任务处理：应用层加载聚合、构造上下文并调用 DiscMoveService。
 * <p>MOVE 不再经过 Process Manager；持久化/事件/终态由本处理器负责。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveTaskHandler {
    private final TaskDeviceResolver deviceResolver;

    private final TaskRepository taskRepository;
    private final DiscRepository discRepository;
    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DiscMoveDomainService discMoveDomainService;
    private final TaskTerminationPolicy terminationPolicy;
    private final EventBus eventBus;
    private final TransactionRunner transactionRunner;

    public void handle(TaskId taskId) {
        Task task = taskRepository.getById(taskId);
        if (task == null) {
            return;
        }
        MoveSpec spec = task.getSpec() instanceof MoveSpec m ? m : null;
        if (spec == null || deviceResolver.resolve(task) == null) {
            terminationPolicy.onFailure(taskId, spec != null ? spec.driveId() : null,
                    "MOVE_REQUEST_INVALID", "缺少 MoveSpec 或 deviceId");
            return;
        }
        Disc disc = discRepository.getById(spec.discId());
        if (disc == null) {
            terminationPolicy.onFailure(taskId, spec.driveId(), "DISC_NOT_FOUND",
                    "光盘不存在: " + spec.discId().value());
            return;
        }
        Device device = deviceRepository.getById(deviceResolver.resolve(task));
        if (device == null) {
            terminationPolicy.onFailure(taskId, spec.driveId(), "DEVICE_NOT_FOUND",
                    "设备不存在: " + deviceResolver.resolve(task).value());
            return;
        }

        if (disc.getCurrentLocation() instanceof DiscLocation.InMagazineSlot from) {
            handleSlotToDrive(task, spec, disc, device, from);
            return;
        }
        if (disc.getCurrentLocation() instanceof DiscLocation.InDrive from) {
            handleDriveToSlot(task, spec, disc, device, from);
            return;
        }
        terminationPolicy.onFailure(taskId, spec.driveId(), "INVALID_SOURCE",
                "光盘不在可移盘位置: " + disc.getCurrentLocation());
    }

    private void handleSlotToDrive(Task task, MoveSpec spec, Disc disc, Device device,
                                   DiscLocation.InMagazineSlot from) {
        Magazine source = magazineRepository.getById(from.magazineId());
        Drive drive = driveRepository.getById(spec.driveId());
        if (source == null || drive == null) {
            terminationPolicy.onFailure(task.getTaskId(), spec.driveId(), "RESOURCE_NOT_FOUND",
                    "源盘匣或目标光驱不存在");
            return;
        }
        DiscMoveContext.SlotToDrive context = new DiscMoveContext.SlotToDrive(
                task.getTaskId(), disc, device, source, from, drive,
                new DiscLocation.InDrive(spec.driveId()));
        applyResult(task, spec, discMoveDomainService.moveDiscFromSlotToDrive(context), List.of(device, source, drive, disc));
    }

    private void handleDriveToSlot(Task task, MoveSpec spec, Disc disc, Device device,
                                   DiscLocation.InDrive from) {
        if (!from.driveId().equals(spec.driveId())) {
            terminationPolicy.onFailure(task.getTaskId(), spec.driveId(), "INVALID_SOURCE",
                    "光盘不在指定光驱内");
            return;
        }
        Drive sourceDrive = driveRepository.getById(spec.driveId());
        if (sourceDrive == null) {
            terminationPolicy.onFailure(task.getTaskId(), spec.driveId(), "DRIVE_NOT_FOUND",
                    "源光驱不存在");
            return;
        }
        if (!(disc.getHomeLocation() instanceof DiscLocation.InMagazineSlot home)) {
            terminationPolicy.onFailure(task.getTaskId(), spec.driveId(), "HOME_LOCATION_INVALID",
                    "光盘没有原盘匣位置");
            return;
        }
        Magazine target = magazineRepository.getById(home.magazineId());
        if (target == null) {
            terminationPolicy.onFailure(task.getTaskId(), spec.driveId(), "MAGAZINE_NOT_FOUND",
                    "光盘原盘匣不存在");
            return;
        }
        if (!sameDevice(device.getDeviceId(), sourceDrive.getDeviceId(),
                disc.getDeviceId(), target.getDeviceId())) {
            terminationPolicy.onFailure(task.getTaskId(), spec.driveId(), "CROSS_DEVICE_RETURN",
                    "不允许跨设备还盘");
            return;
        }
        DiscMoveContext.DriveToSlot context = new DiscMoveContext.DriveToSlot(
                task.getTaskId(), disc, device, sourceDrive, from, target, home);
        applyResult(task, spec, discMoveDomainService.moveDiscFromDriveToSlot(context),
                List.of(device, sourceDrive, target, disc));
    }

    private void applyResult(Task task, MoveSpec spec, DiscMoveResult result, List<Aggregate> aggregates) {
        transactionRunner.run(() -> {
            aggregates.forEach(this::save);
            result.events().forEach(eventBus::post);

            if (result.success()) {
                task.complete("SUCCESS");
                taskRepository.update(task);
                postTaskEvents(task);
            } else {
                terminationPolicy.onFailure(task.getTaskId(), spec.driveId(),
                        result.errorCode(), result.message());
            }
        });
    }

    private boolean sameDevice(DeviceId taskDevice, DeviceId... ids) {
        if (taskDevice == null) {
            return false;
        }
        for (DeviceId id : ids) {
            if (!taskDevice.equals(id)) {
                return false;
            }
        }
        return true;
    }
    private void postTaskEvents(Task task) {
        for (DomainEvent event : task.pullEvents()) {
            eventBus.post(event);
        }
    }

    private void save(Aggregate aggregate) {
        if (aggregate instanceof Device d) {
            deviceRepository.save(d);
        } else if (aggregate instanceof Magazine m) {
            magazineRepository.save(m);
        } else if (aggregate instanceof Drive d) {
            driveRepository.save(d);
        } else if (aggregate instanceof Disc d) {
            discRepository.save(d);
        }
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }
}
