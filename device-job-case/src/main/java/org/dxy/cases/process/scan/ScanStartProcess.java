package org.dxy.cases.process.scan;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.cases.support.TaskDeviceResolver;
import org.springframework.stereotype.Component;

/**
 * 扫描启动阶段：绑定、占用光驱、从盘匣取盘。
 */
@Component
@RequiredArgsConstructor
public class ScanStartProcess {
    private final TaskDeviceResolver deviceResolver;

    private final ScanTaskSupport support;
    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DiscRepository discRepository;
    private final StateSyncPolicy stateSyncPolicy;
    private final EventBus eventBus;

    public void start(Task task) {
        bindDisc(task);
        reserveDrive(task);
        rotateSource(task);
        openSource(task);
        pickDisc(task);
        closeSource(task);
    }

    private void bindDisc(Task task) {
        Disc disc = discRepository.getById(support.discId(task));
        if (disc == null) {
            throw new IllegalStateException("光盘不存在: " + support.discId(task).value());
        }
        disc.bindForScan(task.getTaskId());
        save(disc);
    }

    private void reserveDrive(Task task) {
        Drive drive = drive(task);
        drive.reserve(task.getTaskId());
        save(drive);
    }

    private void rotateSource(Task task) {
        DiscPosition source = requirePosition(support.sourceLocation(task));
        Device device = device(task);
        device.rotateDrum(task.getTaskId(), source.column());
        save(device);
    }

    private void openSource(Task task) {
        Magazine magazine = magazine(task, support.sourceLocation(task));
        magazine.open(task.getTaskId());
        save(magazine);
    }

    private void pickDisc(Task task) {
        Device device = device(task);
        device.pickDisc(task.getTaskId(), support.discId(task), support.sourceLocation(task));
        save(device);
    }

    private void closeSource(Task task) {
        Magazine magazine = magazine(task, support.sourceLocation(task));
        stateSyncPolicy.onDiscPicked(task.getTaskId(), support.discId(task), magazine,
                support.sourceLocation(task).discSlot());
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
            throw new IllegalStateException("缺少盘匣槽位");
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
        } else if (aggregate instanceof Disc disc) {
            discRepository.save(disc);
        }
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }
}
