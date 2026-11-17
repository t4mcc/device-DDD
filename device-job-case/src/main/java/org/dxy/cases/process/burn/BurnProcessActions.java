package org.dxy.cases.process.burn;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.event.exec.BurnFailedEvent;
import org.dxy.domain.event.exec.BurnStartedEvent;
import org.dxy.domain.exception.DiscSerialNumberConflictException;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.domain.model.vo.DiscSerialNumber;
import org.springframework.stereotype.Component;

/**
 * BURN 流程动作：装载、刻录、归还全部由本类独立实现。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BurnProcessActions {

    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DiscRepository discRepository;
    private final DeviceExecution deviceExecution;
    private final StateSyncPolicy stateSyncPolicy;
    private final EventBus eventBus;

    public void bindDisc(ProcessContext context) {
        Disc disc = discRepository.getById(context.discId());
        if (disc == null) {
            throw new IllegalStateException("光盘不存在: " + context.discIdRaw());
        }
        if (!disc.isAvailableForBurn()) {
            disc.bindFailed(context.taskId(), "DISC_NOT_AVAILABLE",
                    "光盘未登记型号/容量、已禁用或不在库");
            save(disc);
            return;
        }
        if (!disc.bind(context.taskId())) {
            save(disc);
            return;
        }
        save(disc);
    }

    public void reserveDrive(ProcessContext context) {
        Drive drive = drive(context);
        if (!drive.reserve(context.taskId())) {
            save(drive);
            return;
        }
        save(drive);
    }

    public void rotateSource(ProcessContext context) {
        DiscPosition source = requirePosition(context.sourceLocation(), "源槽位");
        Device device = device(context);
        device.rotateDrum(context.taskId(), source.column());
        save(device);
    }

    public void openSource(ProcessContext context) {
        Magazine magazine = magazine(context, context.sourceLocation());
        magazine.open(context.taskId());
        save(magazine);
    }

    public void pickDisc(ProcessContext context) {
        Device device = device(context);
        device.pickDisc(context.taskId(), context.discId(), context.sourceLocation());
        save(device);
    }

    public void closeSource(ProcessContext context) {
        Magazine magazine = magazine(context, context.sourceLocation());
        stateSyncPolicy.onDiscPicked(context.taskId(), context.discId(), magazine,
                context.sourceLocation().discSlot());
        magazine.close(context.taskId());
        save(magazine);
    }

    public void carryToDrive(ProcessContext context) {
        CarryTarget target = CarryTarget.toDrive(context.driveId());
        HardwareResults.requireSuccess(deviceExecution.carryMove(context.deviceId(), target), "机械手搬运");
        Device device = device(context);
        device.carryMove(context.taskId(), context.discId(), target);
        save(device);
    }

    public void ejectTrayLoad(ProcessContext context) {
        Drive drive = drive(context);
        drive.ejectTray(context.taskId());
        save(drive);
    }

    public void placeToDrive(ProcessContext context) {
        Device device = device(context);
        device.placeDisc(context.taskId(), context.discId(), LocationType.DRIVE, context.driveIdRaw());
        save(device);
    }

    public void retractTrayLoad(ProcessContext context) {
        stateSyncPolicy.onDiscPlacedToDrive(context.taskId(), context.discId(), context.driveId());
        Drive drive = drive(context);
        drive.retractTray(context.taskId());
        save(drive);
    }

    public void ejectTrayReturn(ProcessContext context) {
        Drive drive = drive(context);
        drive.ejectTray(context.taskId());
        save(drive);
    }

    public void pickFromDrive(ProcessContext context) {
        Device device = device(context);
        device.pickDisc(context.taskId(), context.discId(), null);
        save(device);
    }

    public void retractTrayReturn(ProcessContext context) {
        stateSyncPolicy.onDiscPickedFromDrive(context.taskId(), context.discId(), context.driveId());
        Drive drive = drive(context);
        drive.retractTray(context.taskId());
        save(drive);
    }

    public void rotateHome(ProcessContext context) {
        DiscPosition home = requirePosition(context.homeLocation(), "归还槽位");
        Device device = device(context);
        device.rotateDrum(context.taskId(), home.column());
        save(device);
    }

    public void openHome(ProcessContext context) {
        Magazine magazine = magazine(context, context.homeLocation());
        magazine.open(context.taskId());
        save(magazine);
    }

    public void carryHome(ProcessContext context) {
        CarryTarget target = CarryTarget.toSlot(context.homeLocation());
        HardwareResults.requireSuccess(deviceExecution.carryMove(context.deviceId(), target), "机械手搬运");
        Device device = device(context);
        device.carryMove(context.taskId(), context.discId(), target);
        save(device);
    }

    public void placeHome(ProcessContext context) {
        DiscPosition home = requirePosition(context.homeLocation(), "归还槽位");
        Device device = device(context);
        device.placeDisc(context.taskId(), context.discId(), LocationType.SLOT, (long) home.discSlot());
        save(device);
    }

    public void closeHome(ProcessContext context) {
        Magazine magazine = magazine(context, context.homeLocation());
        stateSyncPolicy.onDiscPlacedToSlot(context.taskId(), context.discId(), magazine, context.homeLocation());
        magazine.close(context.taskId());
        save(magazine);
    }

    /** 执行阶段只调用刻录，事件类型保持与拆分前一致。 */
    public void execute(ProcessContext context) {
        DeviceResult result = context.logicalDiscId() != null
                ? deviceExecution.startBurn(context.driveId(), context.logicalDiscId())
                : deviceExecution.startBurn(context.driveId());
        eventBus.post(BurnStartedEvent.builder()
                .deviceId(context.deviceId()).taskId(context.taskId())
                .discId(context.discId()).driveId(context.driveId()).build());
        if (result.isSuccess()) {
            assignSerialNumber(context, result);
            eventBus.post(BurnCompletedEvent.builder()
                    .deviceId(context.deviceId()).taskId(context.taskId())
                    .discId(context.discId()).driveId(context.driveId()).result("SUCCESS").build());
        } else {
            eventBus.post(BurnFailedEvent.builder()
                    .deviceId(context.deviceId()).taskId(context.taskId())
                    .discId(context.discId()).driveId(context.driveId())
                    .errorCode(result.getErrorCode() != null ? result.getErrorCode() : "EXECUTE_FAILED")
                    .reason(result.getMessage() != null ? result.getMessage() : "执行失败")
                    .build());
        }
    }

    public void complete(ProcessContext context) {
        // 完成由 PM 统一处理
    }

    private void assignSerialNumber(ProcessContext context, DeviceResult result) {
        if (result.getSerialNumber() == null || result.getSerialNumber().isBlank() || context.discId() == null) {
            return;
        }
        Disc disc = discRepository.getById(context.discId());
        if (disc == null) {
            log.warn("[刻录] 序列号回写时光盘不存在 | discId={}", context.discId().value());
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

    private Device device(ProcessContext context) {
        Device device = deviceRepository.getById(context.deviceId());
        if (device == null) {
            throw new IllegalStateException("设备不存在: " + context.deviceId());
        }
        return device;
    }

    private Drive drive(ProcessContext context) {
        Drive drive = driveRepository.getById(context.driveId());
        if (drive == null) {
            throw new IllegalStateException("光驱不存在: " + context.driveIdRaw());
        }
        return drive;
    }

    private Magazine magazine(ProcessContext context, DiscPosition position) {
        DiscPosition pos = requirePosition(position, "盘匣槽位");
        Magazine magazine = magazineRepository.getOneByCoordinate(context.deviceId(), pos.column(), pos.layer(), pos.magazineSlot());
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
