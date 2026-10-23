package org.dxy.cases.process.move;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessStartContext;
import org.dxy.domain.event.DomainEvent;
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
import org.dxy.domain.service.DiscMovePlanner;
import org.dxy.type.constant.LocationType;
import org.springframework.stereotype.Component;

/**
 * MOVE 流程的动作实现：只负责"执行一步 + 落库/发事件"，不关心流程状态。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveProcessActions {

    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DiscRepository discRepository;
    private final DeviceExecution deviceExecution;
    private final StateSyncPolicy stateSyncPolicy;
    private final EventBus eventBus;
    private final DiscMovePlanner discMoveService = new DiscMovePlanner();

    /** 装盘前置校验：源盘在库、目标光驱空闲、机械手空闲。 */
    public void validate(ProcessStartContext context) {
        Device device = deviceRepository.load(context.getDeviceId());
        if (device == null) {
            throw new IllegalStateException("设备不存在: " + context.getDeviceId().value());
        }
        Disc disc = discRepository.getById(context.getDiscId());
        Magazine source = magazine(context.getSourceLocation());
        Drive target = driveRepository.getById(context.getDriveId());
        discMoveService.planLoad(disc, source, device.getRobot(), target, device, context.getSourceLocation());
    }

    public void acquireLock(ProcessContext context) {
        Device device = device(context);
        device.acquireLock(context.taskId());
        save(device);
    }

    public void bindDisc(ProcessContext context) {
        Disc disc = discRepository.getById(context.discId());
        if (disc == null) {
            throw new IllegalStateException("光盘不存在: " + context.discIdRaw());
        }
        if (!disc.bind(context.taskId())) {
            save(disc);
            return;
        }
        save(disc);
    }

    public void rotateToSource(ProcessContext context) {
        DiscPosition source = requirePosition(context.sourceLocation(), "源槽位");
        Device device = device(context);
        device.rotateDrum(context.taskId(), source.column());
        save(device);
    }

    public void openSource(ProcessContext context) {
        Magazine magazine = magazine(context.sourceLocation());
        magazine.open(context.taskId());
        save(magazine);
    }

    public void pickDisc(ProcessContext context) {
        Device device = device(context);
        device.pickDisc(context.taskId(), context.discId(), context.sourceLocation());
        save(device);
    }

    public void closeSource(ProcessContext context) {
        Magazine magazine = magazine(context.sourceLocation());
        stateSyncPolicy.onDiscPicked(context.taskId(), context.discId(), magazine,
                context.sourceLocation().discIndex());
        magazine.close(context.taskId());
        save(magazine);
    }

    public void carryToTarget(ProcessContext context) {
        CarryTarget target = CarryTarget.toDrive(context.deviceId(), context.driveId());
        deviceExecution.carryMove(context.deviceId(), target);
        Device device = device(context);
        device.carryMove(context.taskId(), context.discId(), target);
        save(device);
    }

    public void ejectTray(ProcessContext context) {
        Drive drive = drive(context);
        drive.ejectTray(context.taskId());
        save(drive);
    }

    public void placeDisc(ProcessContext context) {
        Device device = device(context);
        device.placeDisc(context.taskId(), context.discId(), LocationType.DRIVE, context.driveIdRaw());
        save(device);
    }

    public void retractTray(ProcessContext context) {
        stateSyncPolicy.onDiscPlacedToDrive(context.taskId(), context.discId(), context.driveId());
        Drive drive = drive(context);
        drive.retractTray(context.taskId());
        save(drive);
    }

    /** 完成动作本身无副作用：任务成功/执行权释放由 ProcessManager 统一处理。 */
    public void complete(ProcessContext context) {
        // no-op
    }

    private Device device(ProcessContext context) {
        Device device = deviceRepository.load(context.deviceId());
        if (device == null) {
            throw new IllegalStateException("设备不存在: " + context.deviceIdRaw());
        }
        return device;
    }

    private Drive drive(ProcessContext context) {
        Drive drive = driveRepository.getById(context.driveId());
        if (drive == null) {
            throw new IllegalStateException("目标光驱不存在: " + context.driveIdRaw());
        }
        return drive;
    }

    private Magazine magazine(DiscPosition position) {
        DiscPosition pos = requirePosition(position, "盘匣槽位");
        Magazine magazine = magazineRepository.findByCoordinate(pos.column(), pos.layer(), pos.slot());
        if (magazine == null) {
            throw new IllegalStateException("盘匣不存在: " + pos.column() + "/" + pos.layer() + "/" + pos.slot());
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
