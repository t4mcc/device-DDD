package org.dxy.cases.process.transfer;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.process.ProcessContext;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.event.exec.BurnFailedEvent;
import org.dxy.domain.event.exec.BurnStartedEvent;
import org.dxy.domain.event.exec.MigrationCompletedEvent;
import org.dxy.domain.event.exec.MigrationFailedEvent;
import org.dxy.domain.event.exec.MigrationStartedEvent;
import org.dxy.domain.event.exec.ScanCompletedEvent;
import org.dxy.domain.event.exec.ScanFailedEvent;
import org.dxy.domain.event.exec.ScanStartedEvent;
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
import org.dxy.type.constant.LocationType;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * BURN/SCAN/MIGRATE 共享动作：预备、装载、执行、归还。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransferProcessActions {

    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DiscRepository discRepository;
    private final DeviceExecution deviceExecution;
    private final StateSyncPolicy stateSyncPolicy;
    private final EventBus eventBus;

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

    public void carryToDrive(ProcessContext context) {
        CarryTarget target = CarryTarget.toDrive(context.deviceId(), context.driveId());
        deviceExecution.carryMove(context.deviceId(), target);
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

    /** 执行阶段：按 taskType 分流到 BURN/SCAN/MIGRATE。 */
    public void execute(ProcessContext context) {
        TaskType taskType = taskType(context);
        DeviceResult result = switch (taskType) {
            case BURN -> {
                DeviceResult r = deviceExecution.startBurn(context.driveId());
                eventBus.post(BurnStartedEvent.builder()
                        .deviceId(context.deviceIdRaw()).taskId(context.taskId())
                        .discId(context.discId()).driveId(context.driveId()).build());
                yield r;
            }
            case SCAN -> {
                DeviceResult r = deviceExecution.startScan(context.driveId());
                eventBus.post(ScanStartedEvent.builder()
                        .deviceId(context.deviceIdRaw()).taskId(context.taskId())
                        .discId(context.discId()).driveId(context.driveId()).build());
                yield r;
            }
            case MIGRATE -> {
                DeviceResult r = deviceExecution.startMigrate(context.driveId());
                eventBus.post(MigrationStartedEvent.builder()
                        .deviceId(context.deviceIdRaw()).taskId(context.taskId())
                        .discId(context.discId()).driveId(context.driveId()).build());
                yield r;
            }
            default -> throw new IllegalStateException("不支持的任务类型: " + taskType);
        };

        if (result.isSuccess()) {
            postCompleted(context, taskType);
        } else {
            postFailed(context, taskType, result);
        }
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
        Magazine magazine = magazine(context.homeLocation());
        magazine.open(context.taskId());
        save(magazine);
    }

    public void carryHome(ProcessContext context) {
        CarryTarget target = CarryTarget.toSlot(context.deviceId(), context.homeLocation());
        deviceExecution.carryMove(context.deviceId(), target);
        Device device = device(context);
        device.carryMove(context.taskId(), context.discId(), target);
        save(device);
    }

    public void placeHome(ProcessContext context) {
        DiscPosition home = requirePosition(context.homeLocation(), "归还槽位");
        Device device = device(context);
        device.placeDisc(context.taskId(), context.discId(), LocationType.SLOT, (long) home.discIndex());
        save(device);
    }

    public void closeHome(ProcessContext context) {
        Magazine magazine = magazine(context.homeLocation());
        stateSyncPolicy.onDiscPlacedToSlot(context.taskId(), context.discId(), magazine, context.homeLocation());
        magazine.close(context.taskId());
        save(magazine);
    }

    public void complete(ProcessContext context) {
        // 完成由 PM 统一处理
    }

    private void postCompleted(ProcessContext context, TaskType taskType) {
        switch (taskType) {
            case BURN -> eventBus.post(BurnCompletedEvent.builder()
                    .deviceId(context.deviceIdRaw()).taskId(context.taskId())
                    .discId(context.discId()).driveId(context.driveId()).result("SUCCESS").build());
            case SCAN -> eventBus.post(ScanCompletedEvent.builder()
                    .deviceId(context.deviceIdRaw()).taskId(context.taskId())
                    .discId(context.discId()).driveId(context.driveId()).result("SUCCESS").build());
            case MIGRATE -> eventBus.post(MigrationCompletedEvent.builder()
                    .deviceId(context.deviceIdRaw()).taskId(context.taskId())
                    .discId(context.discId()).driveId(context.driveId()).result("SUCCESS").build());
            default -> throw new IllegalStateException("不支持的任务类型: " + taskType);
        }
    }

    private void postFailed(ProcessContext context, TaskType taskType, DeviceResult result) {
        String code = result.getErrorCode() != null ? result.getErrorCode() : "EXECUTE_FAILED";
        String reason = result.getMessage() != null ? result.getMessage() : "执行失败";
        switch (taskType) {
            case BURN -> eventBus.post(BurnFailedEvent.builder()
                    .deviceId(context.deviceIdRaw()).taskId(context.taskId())
                    .discId(context.discId()).driveId(context.driveId())
                    .errorCode(code).reason(reason).build());
            case SCAN -> eventBus.post(ScanFailedEvent.builder()
                    .deviceId(context.deviceIdRaw()).taskId(context.taskId())
                    .discId(context.discId()).driveId(context.driveId())
                    .errorCode(code).reason(reason).build());
            case MIGRATE -> eventBus.post(MigrationFailedEvent.builder()
                    .deviceId(context.deviceIdRaw()).taskId(context.taskId())
                    .discId(context.discId()).driveId(context.driveId())
                    .errorCode(code).reason(reason).build());
            default -> throw new IllegalStateException("不支持的任务类型: " + taskType);
        }
    }

    private TaskType taskType(ProcessContext context) {
        String value = context.stringValue("taskType");
        if (value == null) {
            throw new IllegalStateException("缺少 taskType");
        }
        return TaskType.valueOf(value);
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
            throw new IllegalStateException("光驱不存在: " + context.driveIdRaw());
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
