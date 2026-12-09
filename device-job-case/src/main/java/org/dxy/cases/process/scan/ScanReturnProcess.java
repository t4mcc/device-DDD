package org.dxy.cases.process.scan;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.cases.support.TaskDeviceResolver;
import org.springframework.stereotype.Component;

/**
 * 扫描归还阶段。
 */
@Component
@RequiredArgsConstructor
public class ScanReturnProcess {
    private final TaskDeviceResolver deviceResolver;

    private final ScanTaskSupport support;
    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DeviceExecution deviceExecution;
    private final StateSyncPolicy stateSyncPolicy;
    private final EventBus eventBus;

    public void returnHome(Task task) {
        ejectTrayReturn(task);
        pickFromDrive(task);
        retractTrayReturn(task);
        rotateHome(task);
        openHome(task);
        carryHome(task);
        placeHome(task);
        closeHome(task);
    }

    private void ejectTrayReturn(Task task) {
        Drive drive = drive(task);
        drive.ejectTray(task.getTaskId());
        save(drive);
    }

    private void pickFromDrive(Task task) {
        Device device = device(task);
        device.pickDisc(task.getTaskId(), support.discId(task), null);
        save(device);
    }

    private void retractTrayReturn(Task task) {
        stateSyncPolicy.onDiscPickedFromDrive(task.getTaskId(), support.discId(task), support.driveId(task));
        Drive drive = drive(task);
        drive.retractTray(task.getTaskId());
        save(drive);
    }

    private void rotateHome(Task task) {
        DiscPosition home = requirePosition(support.homeLocation(task));
        Device device = device(task);
        device.rotateDrum(task.getTaskId(), home.column());
        save(device);
    }

    private void openHome(Task task) {
        Magazine magazine = magazine(task, support.homeLocation(task));
        magazine.open(task.getTaskId());
        save(magazine);
    }

    private void carryHome(Task task) {
        CarryTarget target = CarryTarget.toSlot(support.homeLocation(task));
        HardwareResults.requireSuccess(deviceExecution.carryMove(deviceResolver.resolve(task), target), "机械手搬运");
        Device device = device(task);
        device.carryMove(task.getTaskId(), support.discId(task), target);
        save(device);
    }

    private void placeHome(Task task) {
        DiscPosition home = requirePosition(support.homeLocation(task));
        Device device = device(task);
        device.placeDisc(task.getTaskId(), support.discId(task), LocationType.SLOT, (long) home.discSlot());
        save(device);
    }

    private void closeHome(Task task) {
        Magazine magazine = magazine(task, support.homeLocation(task));
        stateSyncPolicy.onDiscPlacedToSlot(task.getTaskId(), support.discId(task), magazine,
                support.homeLocation(task));
        magazine.close(task.getTaskId());
        save(magazine);
    }

    private Device device(Task task) {
        Device device = deviceRepository.getById(deviceResolver.resolve(task));
        if (device == null) {
            throw new IllegalStateException("设备不存在: " + deviceResolver.resolve(task));
        }
        return device;
    }

    private Drive drive(Task task) {
        Drive drive = driveRepository.getById(support.driveId(task));
        if (drive == null) {
            throw new IllegalStateException("光驱不存在: " + support.driveId(task).value());
        }
        return drive;
    }

    private Magazine magazine(Task task, DiscPosition position) {
        DiscPosition pos = requirePosition(position);
        Magazine magazine = magazineRepository.getOneByCoordinate(deviceResolver.resolve(task),
                pos.column(), pos.layer(), pos.magazineSlot());
        if (magazine == null) {
            throw new IllegalStateException("盘匣不存在: "
                    + pos.column() + "/" + pos.layer() + "/" + pos.magazineSlot());
        }
        return magazine;
    }

    private DiscPosition requirePosition(DiscPosition position) {
        if (position == null) {
            throw new IllegalStateException("缺少归还槽位");
        }
        return position;
    }

    private void save(Aggregate aggregate) {
        if (aggregate instanceof Device device) {
            deviceRepository.save(device);
        } else if (aggregate instanceof Magazine magazine) {
            magazineRepository.save(magazine);
        } else if (aggregate instanceof Drive drive) {
            driveRepository.save(drive);
        }
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }
}
