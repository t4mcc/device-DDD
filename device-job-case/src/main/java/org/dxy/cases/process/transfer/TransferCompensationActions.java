package org.dxy.cases.process.transfer;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.process.CompensationEntry;
import org.dxy.cases.process.ProcessContext;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.type.constant.LocationType;
import org.springframework.stereotype.Component;

/**
 * Transfer 的逆向补偿动作（装载阶段回源、归还阶段关闭/收片）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransferCompensationActions {

    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DiscRepository discRepository;
    private final DeviceExecution deviceExecution;
    private final StateSyncPolicy stateSyncPolicy;
    private final EventBus eventBus;

    /** OPEN_SOURCE：关闭源盘匣。 */
    public void closeSource(ProcessContext context, CompensationEntry entry) {
        closeMagazine(context, context.sourceLocation(), "源盘匣");
    }

    /** OPEN_HOME：关闭归还盘匣。 */
    public void closeHome(ProcessContext context, CompensationEntry entry) {
        closeMagazine(context, context.homeLocation(), "归还盘匣");
    }

    /** PICK_DISC：把光盘送回源槽位。 */
    public void returnToSource(ProcessContext context, CompensationEntry entry) {
        DiscPosition source = context.sourceLocation();
        if (source == null || context.discId() == null) {
            return;
        }
        Disc disc = discRepository.getById(context.discId());
        if (disc != null && disc.getCurrentLocation() instanceof DiscLocation.InMagazineSlot slot) {
            Magazine current = magazineRepository.getById(slot.magazineId());
            if (current != null && context.discId().equals(current.getSlots().get(slot.slotIndex()))) {
                current.close(context.taskId());
                save(current);
                return;
            }
        }

        Device device = device(context);
        DiscId carrying = device.getRobot() != null ? device.getRobot().getCarryingDiscId() : null;
        if (carrying == null) {
            return;
        }
        CarryTarget target = CarryTarget.toSlot(context.deviceId(), source);
        deviceExecution.carryMove(context.deviceId(), target);
        device.carryMove(context.taskId(), carrying, target);
        device.placeDisc(context.taskId(), carrying, LocationType.SLOT, (long) source.discIndex());
        save(device);

        Magazine magazine = magazine(source);
        stateSyncPolicy.onDiscPlacedToSlot(context.taskId(), carrying, magazine, source);
        magazine.close(context.taskId());
        save(magazine);
    }

    /** CARRY_TO_DRIVE：机械手退回源侧。 */
    public void carryBackToSource(ProcessContext context, CompensationEntry entry) {
        DiscPosition source = context.sourceLocation();
        if (source == null) {
            return;
        }
        CarryTarget target = CarryTarget.toSlot(context.deviceId(), source);
        deviceExecution.carryMove(context.deviceId(), target);
        Device device = device(context);
        DiscId carrying = device.getRobot() != null ? device.getRobot().getCarryingDiscId() : null;
        if (carrying != null) {
            device.carryMove(context.taskId(), carrying, target);
            save(device);
        }
    }

    /** EJECT_TRAY_LOAD / EJECT_TRAY_RETURN：收回抽片。 */
    public void retractTray(ProcessContext context, CompensationEntry entry) {
        if (context.driveIdRaw() == null) {
            return;
        }
        Drive drive = driveRepository.getById(context.driveId());
        if (drive == null) {
            return;
        }
        drive.retractTray(context.taskId());
        save(drive);
    }

    /** PLACE_TO_DRIVE：尝试从光驱取回并送回源槽位；失败转人工。 */
    public void recoverFromDrive(ProcessContext context, CompensationEntry entry) {
        if (context.driveIdRaw() == null) {
            return;
        }
        Drive drive = driveRepository.getById(context.driveId());
        if (drive == null || drive.getCurrentDiscId() == null) {
            return;
        }
        DiscId discId = drive.getCurrentDiscId();
        drive.ejectTray(context.taskId());
        save(drive);

        Device device = device(context);
        device.pickDisc(context.taskId(), discId, null);
        save(device);

        DiscPosition source = context.sourceLocation();
        if (source == null) {
            throw new IllegalStateException("放盘补偿失败：源槽位未知");
        }
        CarryTarget target = CarryTarget.toSlot(context.deviceId(), source);
        deviceExecution.carryMove(context.deviceId(), target);
        device.carryMove(context.taskId(), discId, target);
        device.placeDisc(context.taskId(), discId, LocationType.SLOT, (long) source.discIndex());
        save(device);

        Magazine magazine = magazine(source);
        stateSyncPolicy.onDiscPlacedToSlot(context.taskId(), discId, magazine, source);
        magazine.close(context.taskId());
        save(magazine);
    }

    private void closeMagazine(ProcessContext context, DiscPosition position, String name) {
        if (position == null) {
            return;
        }
        Magazine magazine = magazine(position);
        magazine.close(context.taskId());
        save(magazine);
    }

    private Device device(ProcessContext context) {
        Device device = deviceRepository.load(context.deviceId());
        if (device == null) {
            throw new IllegalStateException("设备不存在: " + context.deviceIdRaw());
        }
        return device;
    }

    private Magazine magazine(DiscPosition position) {
        Magazine magazine = magazineRepository.findByCoordinate(
                position.column(), position.layer(), position.slot());
        if (magazine == null) {
            throw new IllegalStateException("盘匣不存在: "
                    + position.column() + "/" + position.layer() + "/" + position.slot());
        }
        return magazine;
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
