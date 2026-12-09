package org.dxy.cases.process.scan;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.cases.support.TaskDeviceResolver;
import org.springframework.stereotype.Component;

/**
 * 扫描移盘阶段：从盘匣搬到光驱并装盘。
 */
@Component
@RequiredArgsConstructor
public class ScanMoveProcess {
    private final TaskDeviceResolver deviceResolver;

    private final ScanTaskSupport support;
    private final DeviceRepository deviceRepository;
    private final DriveRepository driveRepository;
    private final DeviceExecution deviceExecution;
    private final StateSyncPolicy stateSyncPolicy;
    private final EventBus eventBus;

    public void loadToDrive(Task task) {
        carryToDrive(task);
        ejectTrayLoad(task);
        placeToDrive(task);
        retractTrayLoad(task);
    }

    private void carryToDrive(Task task) {
        CarryTarget target = CarryTarget.toDrive(support.driveId(task));
        HardwareResults.requireSuccess(deviceExecution.carryMove(deviceResolver.resolve(task), target), "机械手搬运");
        Device device = device(task);
        device.carryMove(task.getTaskId(), support.discId(task), target);
        save(device);
    }

    private void ejectTrayLoad(Task task) {
        Drive drive = drive(task);
        drive.ejectTray(task.getTaskId());
        save(drive);
    }

    private void placeToDrive(Task task) {
        Device device = device(task);
        device.placeDisc(task.getTaskId(), support.discId(task), LocationType.DRIVE,
                support.driveId(task).value());
        save(device);
    }

    private void retractTrayLoad(Task task) {
        stateSyncPolicy.onDiscPlacedToDrive(task.getTaskId(), support.discId(task), support.driveId(task));
        Drive drive = drive(task);
        drive.retractTray(task.getTaskId());
        save(drive);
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

    private void save(Aggregate aggregate) {
        if (aggregate instanceof Device device) {
            deviceRepository.save(device);
        } else if (aggregate instanceof Drive drive) {
            driveRepository.save(drive);
        }
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }
}
