package org.dxy.cases.process.burn;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.event.exec.BurnFailedEvent;
import org.dxy.domain.event.exec.BurnStartedEvent;
import org.dxy.domain.exception.DiscSerialNumberConflictException;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.BurnSpec;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DiscSideRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.domain.model.vo.DiscSerialNumber;
import org.dxy.cases.support.TaskDeviceResolver;
import org.springframework.stereotype.Component;

/**
 * BURN 流程动作：装载、刻录、归还全部由本类独立实现。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BurnProcessActions {
    private final TaskDeviceResolver deviceResolver;

    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DiscRepository discRepository;
    private final DiscSideRepository discSideRepository;
    private final DeviceExecution deviceExecution;
    private final StateSyncPolicy stateSyncPolicy;
    private final EventBus eventBus;

    public void bindDisc(Task task) {
        Disc disc = discRepository.getById(discId(task));
        if (disc == null) {
            throw new IllegalStateException("光盘不存在: " + value(discId(task)));
        }
        if (!disc.hasRegisteredSpec()) {
            disc.bindFailed(task.getTaskId(), "DISC_NOT_REGISTERED", "光盘未登记型号");
            save(disc);
            return;
        }
        DiscSide side = discSideRepository.findByDiscIdAndSide(disc.getDiscId(), disc.getFaceUpSide());
        if (!disc.isInLibrary() || side == null || !side.isWritable()) {
            disc.bindFailed(task.getTaskId(), "DISC_NOT_AVAILABLE",
                    "光盘不在库、当前盘面不可写或已被禁用");
            save(disc);
            return;
        }
        if (!disc.bind(task.getTaskId())) {
            save(disc);
            return;
        }
        save(disc);
    }

    public void reserveDrive(Task task) {
        Drive drive = drive(task);
        if (!drive.reserve(task.getTaskId())) {
            save(drive);
            return;
        }
        save(drive);
    }

    public void rotateSource(Task task) {
        DiscPosition source = requirePosition(sourceLocation(task), "源槽位");
        Device device = device(task);
        device.rotateDrum(task.getTaskId(), source.column());
        save(device);
    }

    public void openSource(Task task) {
        Magazine magazine = magazine(task, sourceLocation(task));
        magazine.open(task.getTaskId());
        save(magazine);
    }

    public void pickDisc(Task task) {
        Device device = device(task);
        device.pickDisc(task.getTaskId(), discId(task), sourceLocation(task));
        save(device);
    }

    public void closeSource(Task task) {
        Magazine magazine = magazine(task, sourceLocation(task));
        stateSyncPolicy.onDiscPicked(task.getTaskId(), discId(task), magazine,
                sourceLocation(task).discSlot());
        magazine.close(task.getTaskId());
        save(magazine);
    }

    public void carryToDrive(Task task) {
        CarryTarget target = CarryTarget.toDrive(driveId(task));
        HardwareResults.requireSuccess(deviceExecution.carryMove(deviceResolver.resolve(task), target), "机械手搬运");
        Device device = device(task);
        device.carryMove(task.getTaskId(), discId(task), target);
        save(device);
    }

    public void ejectTrayLoad(Task task) {
        Drive drive = drive(task);
        drive.ejectTray(task.getTaskId());
        save(drive);
    }

    public void placeToDrive(Task task) {
        Device device = device(task);
        device.placeDisc(task.getTaskId(), discId(task), LocationType.DRIVE, value(driveId(task)));
        save(device);
    }

    public void retractTrayLoad(Task task) {
        stateSyncPolicy.onDiscPlacedToDrive(task.getTaskId(), discId(task), driveId(task));
        Drive drive = drive(task);
        drive.retractTray(task.getTaskId());
        save(drive);
    }

    public void ejectTrayReturn(Task task) {
        Drive drive = drive(task);
        drive.ejectTray(task.getTaskId());
        save(drive);
    }

    public void pickFromDrive(Task task) {
        Device device = device(task);
        device.pickDisc(task.getTaskId(), discId(task), null);
        save(device);
    }

    public void retractTrayReturn(Task task) {
        stateSyncPolicy.onDiscPickedFromDrive(task.getTaskId(), discId(task), driveId(task));
        Drive drive = drive(task);
        drive.retractTray(task.getTaskId());
        save(drive);
    }

    public void rotateHome(Task task) {
        DiscPosition home = requirePosition(homeLocation(task), "归还槽位");
        Device device = device(task);
        device.rotateDrum(task.getTaskId(), home.column());
        save(device);
    }

    public void openHome(Task task) {
        Magazine magazine = magazine(task, homeLocation(task));
        magazine.open(task.getTaskId());
        save(magazine);
    }

    public void carryHome(Task task) {
        CarryTarget target = CarryTarget.toSlot(homeLocation(task));
        HardwareResults.requireSuccess(deviceExecution.carryMove(deviceResolver.resolve(task), target), "机械手搬运");
        Device device = device(task);
        device.carryMove(task.getTaskId(), discId(task), target);
        save(device);
    }

    public void placeHome(Task task) {
        DiscPosition home = requirePosition(homeLocation(task), "归还槽位");
        Device device = device(task);
        device.placeDisc(task.getTaskId(), discId(task), LocationType.SLOT, (long) home.discSlot());
        save(device);
    }

    public void closeHome(Task task) {
        Magazine magazine = magazine(task, homeLocation(task));
        stateSyncPolicy.onDiscPlacedToSlot(task.getTaskId(), discId(task), magazine, homeLocation(task));
        magazine.close(task.getTaskId());
        save(magazine);
    }

    /** 执行阶段只调用刻录，事件类型保持与拆分前一致。 */
    public void execute(Task task) {
        DeviceResult result = logicalDiscId(task) != null
                ? deviceExecution.startBurn(driveId(task), logicalDiscId(task))
                : deviceExecution.startBurn(driveId(task));
        eventBus.post(BurnStartedEvent.builder()
                .deviceId(deviceResolver.resolve(task)).taskId(task.getTaskId())
                .discId(discId(task)).driveId(driveId(task)).build());
        if (result.isSuccess()) {
            assignSerialNumber(task, result);
            eventBus.post(BurnCompletedEvent.builder()
                    .deviceId(deviceResolver.resolve(task)).taskId(task.getTaskId())
                    .discId(discId(task)).driveId(driveId(task)).result("SUCCESS").build());
        } else {
            eventBus.post(BurnFailedEvent.builder()
                    .deviceId(deviceResolver.resolve(task)).taskId(task.getTaskId())
                    .discId(discId(task)).driveId(driveId(task))
                    .errorCode(result.getErrorCode() != null ? result.getErrorCode() : "EXECUTE_FAILED")
                    .reason(result.getMessage() != null ? result.getMessage() : "执行失败")
                    .build());
        }
    }

    public void complete(Task task) {
        // 完成由 PM 统一处理
    }

    private void assignSerialNumber(Task task, DeviceResult result) {
        if (result.getSerialNumber() == null || result.getSerialNumber().isBlank() || discId(task) == null) {
            return;
        }
        Disc disc = discRepository.getById(discId(task));
        if (disc == null) {
            log.warn("[刻录] 序列号回写时光盘不存在 | discId={}", discId(task).value());
            return;
        }
        DiscSerialNumber serialNumber = new DiscSerialNumber(result.getSerialNumber());
        if (discRepository.existsBySerialNumber(serialNumber)
                && !serialNumber.equals(disc.getSerialNumber())) {
            throw new DiscSerialNumberConflictException(
                    "光盘序列号已被其他光盘绑定: " + serialNumber.value());
        }
        disc.assignSerialNumber(serialNumber);
        discRepository.save(disc);
    }

    private BurnSpec spec(Task task) {
        if (!(task.getSpec() instanceof BurnSpec spec)) {
            throw new IllegalStateException("刻录任务规格缺失: " + task.getTaskId().value());
        }
        return spec;
    }

    private DiscId discId(Task task) {
        return spec(task).discId();
    }

    private DriveId driveId(Task task) {
        return spec(task).driveId();
    }

    private LogicalDiscId logicalDiscId(Task task) {
        return spec(task).logicalDiscId();
    }

    private Disc disc(Task task) {
        Disc disc = discRepository.getById(discId(task));
        if (disc == null) {
            throw new IllegalStateException("光盘不存在: " + value(discId(task)));
        }
        return disc;
    }

    private DiscPosition sourceLocation(Task task) {
        return positionOf(disc(task).getCurrentLocation());
    }

    private DiscPosition homeLocation(Task task) {
        return positionOf(disc(task).getHomeLocation());
    }

    private DiscPosition positionOf(DiscLocation location) {
        if (location instanceof DiscLocation.InMagazineSlot slot) {
            var magazine = magazineRepository.getById(slot.magazineId());
            return magazine != null ? magazine.toPosition(slot.discSlot()) : null;
        }
        return null;
    }

    private Long value(Object id) {
        if (id == null) {
            return null;
        }
        if (id instanceof DiscId discId) {
            return discId.value();
        }
        if (id instanceof DriveId driveId) {
            return driveId.value();
        }
        if (id instanceof LogicalDiscId logicalDiscId) {
            return logicalDiscId.value();
        }
        if (id instanceof org.dxy.domain.model.vo.id.DeviceId deviceId) {
            return deviceId.value();
        }
        return null;
    }
    private Device device(Task task) {
        Device device = deviceRepository.getById(deviceResolver.resolve(task));
        if (device == null) {
            throw new IllegalStateException("设备不存在: " + deviceResolver.resolve(task));
        }
        return device;
    }

    private Drive drive(Task task) {
        Drive drive = driveRepository.getById(driveId(task));
        if (drive == null) {
            throw new IllegalStateException("光驱不存在: " + value(driveId(task)));
        }
        return drive;
    }

    private Magazine magazine(Task task, DiscPosition position) {
        DiscPosition pos = requirePosition(position, "盘匣槽位");
        Magazine magazine = magazineRepository.getOneByCoordinate(deviceResolver.resolve(task), pos.column(), pos.layer(), pos.magazineSlot());
        if (magazine == null) {
            throw new IllegalStateException("盘匣不存在: " + pos.column() + "/" + pos.layer() + "/" + pos.magazineSlot());
        }
        return magazine;
    }

    private DiscPosition requirePosition(DiscPosition position, String name) {
        if (position == null) {
            throw new IllegalStateException("缺少" + name);
        }
        return position;
    }

    private void save(Aggregate aggregate) {
        if (aggregate instanceof Device d) {
            deviceRepository.save(d);
        } else if (aggregate instanceof Magazine m) {
            magazineRepository.save(m);
        } else if (aggregate instanceof Drive dr) {
            driveRepository.save(dr);
        } else if (aggregate instanceof Disc dc) {
            discRepository.save(dc);
        }
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }
}
