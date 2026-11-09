package org.dxy.cases.process.context;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessStartContext;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.BurnSpec;
import org.dxy.domain.model.aggregate.spec.DiscDriveSpec;
import org.dxy.domain.model.aggregate.spec.MigrateSpec;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

/**
 * 由统一 Task 构建多步骤执行器所需的启动上下文。
 */
@Component
@RequiredArgsConstructor
public class TaskExecutionContextFactory {

    private final DiscRepository discRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;

    public ProcessStartContext build(Task task) {
        if (!(task.getSpec() instanceof DiscDriveSpec spec)) {
            throw new IllegalStateException("任务缺少光盘/光驱资源: " + task.getTaskType());
        }
        Disc disc = spec.discId() == null ? null : discRepository.getById(spec.discId());
        MigrateReturnMode returnMode = spec instanceof MigrateSpec migrateSpec
                ? migrateSpec.returnMode() : null;
        boolean discAlreadyInDrive = spec instanceof MigrateSpec
                && isDiscInDrive(spec, returnMode);
        return ProcessStartContext.builder()
                .taskId(task.getTaskId())
                .taskType(task.getTaskType())
                .deviceId(task.getDeviceId())
                .discId(spec.discId())
                .driveId(spec.driveId())
                .logicalDiscId(spec instanceof BurnSpec burnSpec ? burnSpec.logicalDiscId() : null)
                .sourceLocation(positionOf(disc != null ? disc.getCurrentLocation() : null))
                .homeLocation(task.getTaskType() == TaskType.MOVE ? null
                        : disc != null ? positionOf(disc.getHomeLocation()) : null)
                .migrateReturnMode(returnMode)
                .discAlreadyInDrive(discAlreadyInDrive)
                .build();
    }

    private boolean isDiscInDrive(DiscDriveSpec spec, MigrateReturnMode returnMode) {
        if (returnMode != MigrateReturnMode.KEEP_DISC || spec.discId() == null || spec.driveId() == null) {
            return false;
        }
        Drive drive = driveRepository.getById(spec.driveId());
        return drive != null && spec.discId().equals(drive.currentDisc());
    }

    private DiscPosition positionOf(DiscLocation location) {
        if (location instanceof DiscLocation.InMagazineSlot slot) {
            Magazine magazine = magazineRepository.getById(slot.magazineId());
            return magazine != null ? magazine.toPosition(slot.discSlot()) : null;
        }
        return null;
    }
}
