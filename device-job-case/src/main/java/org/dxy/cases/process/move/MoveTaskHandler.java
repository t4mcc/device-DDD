package org.dxy.cases.process.move;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.process.Process;
import org.dxy.domain.model.aggregate.process.spec.MoveProcessSpec;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.service.DiscMoveContext;
import org.dxy.domain.service.DiscMoveDomainService;
import org.dxy.domain.service.DiscMoveResult;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * MOVE 任务处理：按流程规格中的源/目标方向加载聚合、构造上下文并调用移盘领域服务。
 * <p>只返回执行结果并保存聚合，不决定任务/流程终态；终态由 {@code MoveProcessManager} 收敛。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveTaskHandler {
    private final DiscRepository discRepository;
    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DiscMoveDomainService discMoveDomainService;
    private final EventBus eventBus;

    /**
     * 执行一次移盘。
     *
     * @param task    移盘任务
     * @param process 已持久化的移盘流程
     * @return 执行结果
     */
    public DiscMoveResult handle(Task task, Process process) {
        if (!(process.getSpec() instanceof MoveProcessSpec spec)) {
            return failure("MOVE_REQUEST_INVALID", "移盘流程缺少规格");
        }
        Disc disc = discRepository.getById(spec.discId());
        if (disc == null) {
            return failure("DISC_NOT_FOUND", "光盘不存在: " + spec.discId().value());
        }
        Device device = deviceRepository.getById(spec.deviceId());
        if (device == null) {
            return failure("DEVICE_NOT_FOUND", "设备不存在: " + spec.deviceId().value());
        }

        try {
            DiscLocation source = spec.source();
            DiscLocation target = spec.target();
            if (source instanceof DiscLocation.InMagazineSlot from
                    && target instanceof DiscLocation.InMagazineSlot to) {
                return slotToSlot(task, spec, disc, device, from, to);
            }
            if (source instanceof DiscLocation.InMagazineSlot from
                    && target instanceof DiscLocation.InDrive to) {
                return slotToDrive(task, spec, disc, device, from, to);
            }
            if (source instanceof DiscLocation.InDrive from
                    && target instanceof DiscLocation.InMagazineSlot to) {
                return driveToSlot(task, spec, disc, device, from, to);
            }
            if (source instanceof DiscLocation.InDrive && target instanceof DiscLocation.InDrive) {
                return failure("MOVE_DRIVE_TO_DRIVE_UNSUPPORTED", "暂不支持光驱到光驱直接移盘");
            }
            return failure("DISC_LOCATION_UNKNOWN", "光盘不在可移盘位置: " + source);
        } catch (RuntimeException e) {
            return failure("MOVE_FAILED", e.getMessage());
        }
    }

    private DiscMoveResult slotToSlot(Task task, MoveProcessSpec spec, Disc disc, Device device,
                                      DiscLocation.InMagazineSlot from, DiscLocation.InMagazineSlot to) {
        Magazine sourceMagazine = magazineRepository.getById(from.magazineId());
        Magazine targetMagazine = magazineRepository.getById(to.magazineId());
        if (sourceMagazine == null || targetMagazine == null) {
            return failure("MAGAZINE_NOT_FOUND", "源盘匣或目标盘匣不存在");
        }
        if (!sameDevice(spec.deviceId(), sourceMagazine.getDeviceId(), targetMagazine.getDeviceId(), disc.getDeviceId())) {
            return failure("CROSS_DEVICE_MOVE", "不允许跨设备移盘");
        }
        DiscMoveResult occupied = targetOccupied(to, disc);
        if (occupied != null) {
            return occupied;
        }
        DiscMoveResult result = discMoveDomainService.moveDiscFromSlotToSlot(new DiscMoveContext.SlotToSlot(
                task.getTaskId(), disc, device, sourceMagazine, from, targetMagazine, to));
        persist(List.of(device, sourceMagazine, targetMagazine, disc), result);
        return result;
    }

    private DiscMoveResult slotToDrive(Task task, MoveProcessSpec spec, Disc disc, Device device,
                                       DiscLocation.InMagazineSlot from, DiscLocation.InDrive to) {
        Magazine sourceMagazine = magazineRepository.getById(from.magazineId());
        Drive targetDrive = driveRepository.getById(to.driveId());
        if (sourceMagazine == null || targetDrive == null) {
            return failure("RESOURCE_NOT_FOUND", "源盘匣或目标光驱不存在");
        }
        if (!sameDevice(spec.deviceId(), sourceMagazine.getDeviceId(), targetDrive.getDeviceId(), disc.getDeviceId())) {
            return failure("CROSS_DEVICE_MOVE", "不允许跨设备移盘");
        }
        DiscMoveResult result = discMoveDomainService.moveDiscFromSlotToDrive(new DiscMoveContext.SlotToDrive(
                task.getTaskId(), disc, device, sourceMagazine, from, targetDrive, to));
        persist(List.of(device, sourceMagazine, targetDrive, disc), result);
        return result;
    }

    private DiscMoveResult driveToSlot(Task task, MoveProcessSpec spec, Disc disc, Device device,
                                       DiscLocation.InDrive from, DiscLocation.InMagazineSlot to) {
        Drive sourceDrive = driveRepository.getById(from.driveId());
        Magazine targetMagazine = magazineRepository.getById(to.magazineId());
        if (sourceDrive == null || targetMagazine == null) {
            return failure("RESOURCE_NOT_FOUND", "源光驱或目标盘匣不存在");
        }
        if (!sameDevice(spec.deviceId(), sourceDrive.getDeviceId(), targetMagazine.getDeviceId(), disc.getDeviceId())) {
            return failure("CROSS_DEVICE_MOVE", "不允许跨设备移盘");
        }
        DiscMoveResult occupied = targetOccupied(to, disc);
        if (occupied != null) {
            return occupied;
        }
        DiscMoveResult result = discMoveDomainService.moveDiscFromDriveToSlot(new DiscMoveContext.DriveToSlot(
                task.getTaskId(), disc, device, sourceDrive, from, targetMagazine, to));
        persist(List.of(device, sourceDrive, targetMagazine, disc), result);
        return result;
    }

    /** 目标槽位已有其他光盘时返回失败结果；空槽位返回 null。 */
    private DiscMoveResult targetOccupied(DiscLocation.InMagazineSlot target, Disc disc) {
        Disc occupant = discRepository.findByCurrentSlot(target.magazineId(), target.discSlot());
        if (occupant != null && !occupant.getDiscId().equals(disc.getDiscId())) {
            return failure("TARGET_SLOT_OCCUPIED", "目标槽位已被占用: " + target.discSlot());
        }
        return null;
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

    private DiscMoveResult failure(String code, String message) {
        return new DiscMoveResult(false, List.of(), null, List.of(), code, message);
    }

    private void persist(List<Aggregate> aggregates, DiscMoveResult result) {
        aggregates.forEach(this::save);
        result.events().forEach(eventBus::post);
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
