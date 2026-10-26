package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.BurnSpec;
import org.dxy.domain.model.aggregate.spec.ClearDriveFaultSpec;
import org.dxy.domain.model.aggregate.spec.ClearRobotFaultSpec;
import org.dxy.domain.model.aggregate.spec.CloseMagazineSpec;
import org.dxy.domain.model.aggregate.spec.DiscDriveSpec;
import org.dxy.domain.model.aggregate.spec.EjectTraySpec;
import org.dxy.domain.model.aggregate.spec.HomeDrumSpec;
import org.dxy.domain.model.aggregate.spec.HomeRobotArmSpec;
import org.dxy.domain.model.aggregate.spec.MigrateSpec;
import org.dxy.domain.model.aggregate.spec.MoveRobotArmSpec;
import org.dxy.domain.model.aggregate.spec.MoveSpec;
import org.dxy.domain.model.aggregate.spec.OpenMagazineSpec;
import org.dxy.domain.model.aggregate.spec.PickDiscSpec;
import org.dxy.domain.model.aggregate.spec.PlaceDiscSpec;
import org.dxy.domain.model.aggregate.spec.RetractTraySpec;
import org.dxy.domain.model.aggregate.spec.RotateDrumSpec;
import org.dxy.domain.model.aggregate.spec.ScanSpec;
import org.dxy.domain.model.aggregate.spec.TaskSpec;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TaskType;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Component;

/**
 * 转换器：Task 聚合 ↔ TaskPO。
 */
@Component
public class TaskConverter {

    public TaskPO toPO(Task task) {
        TaskSpec spec = task.getSpec();
        return TaskPO.builder()
                .id(task.getTaskId().value())
                .taskType(task.getTaskType() != null ? task.getTaskType().name() : null)
                .magazineId(magazineId(spec))
                .discId(discId(spec))
                .driveId(driveId(spec))
                .deviceId(task.getDeviceId() != null ? task.getDeviceId().value() : null)
                .targetColumn(targetColumn(spec))
                .targetLayer(targetLayer(spec))
                .targetSlot(targetSlot(spec))
                .targetDiscIndex(targetDiscIndex(spec))
                .status(task.getStatus() != null ? task.getStatus().name() : null)
                .errorCode(task.getErrorCode())
                .errorReason(task.getErrorReason())
                .build();
    }

    public Task toDomain(TaskPO po) {
        if (po == null) {
            return null;
        }
        return Task.builder()
                .taskId(TaskId.builder().value(po.getId()).build())
                .spec(toSpec(po))
                .deviceId(po.getDeviceId() != null ? DeviceId.builder().value(po.getDeviceId()).build() : null)
                .status(po.getStatus() != null ? TaskStatus.valueOf(po.getStatus()) : null)
                .errorCode(po.getErrorCode())
                .errorReason(po.getErrorReason())
                .build();
    }

    private TaskSpec toSpec(TaskPO po) {
        if (po.getTaskType() == null) {
            return null;
        }
        TaskType type = TaskType.valueOf(po.getTaskType());
        DiscId discId = toDiscId(po.getDiscId());
        DriveId driveId = toDriveId(po.getDriveId());
        MagazineId magazineId = toMagazineId(po.getMagazineId());
        DiscPosition target = toTarget(po);
        return switch (type) {
            case BURN -> new BurnSpec(discId, driveId);
            case SCAN -> new ScanSpec(discId, driveId);
            case MIGRATE -> new MigrateSpec(discId, driveId);
            case MOVE -> new MoveSpec(discId, driveId);
            case OPEN_MAGAZINE -> new OpenMagazineSpec(magazineId);
            case CLOSE_MAGAZINE -> new CloseMagazineSpec(magazineId);
            case PICK_DISC -> new PickDiscSpec(discId);
            case PLACE_DISC -> new PlaceDiscSpec(discId, driveId, target);
            case EJECT_TRAY -> new EjectTraySpec(driveId);
            case RETRACT_TRAY -> new RetractTraySpec(driveId);
            case ROTATE_DRUM -> new RotateDrumSpec(po.getTargetColumn());
            case HOME_DRUM -> new HomeDrumSpec();
            case MOVE_ROBOT_ARM -> new MoveRobotArmSpec(po.getTargetLayer(), po.getTargetSlot());
            case HOME_ROBOT_ARM -> new HomeRobotArmSpec();
            case CLEAR_ROBOT_FAULT -> new ClearRobotFaultSpec();
            case CLEAR_DRIVE_FAULT -> new ClearDriveFaultSpec(driveId);
        };
    }

    private Long magazineId(TaskSpec spec) {
        return spec instanceof OpenMagazineSpec s ? s.magazineId().value()
                : spec instanceof CloseMagazineSpec s ? s.magazineId().value() : null;
    }

    private Long discId(TaskSpec spec) {
        return spec instanceof DiscDriveSpec s && s.discId() != null ? s.discId().value()
                : spec instanceof PickDiscSpec s ? s.discId().value()
                : spec instanceof PlaceDiscSpec s ? s.discId().value() : null;
    }

    private Long driveId(TaskSpec spec) {
        return spec instanceof DiscDriveSpec s && s.driveId() != null ? s.driveId().value()
                : spec instanceof PlaceDiscSpec s && s.driveId() != null ? s.driveId().value()
                : spec instanceof EjectTraySpec s ? s.driveId().value()
                : spec instanceof RetractTraySpec s ? s.driveId().value()
                : spec instanceof ClearDriveFaultSpec s ? s.driveId().value() : null;
    }

    private Integer targetColumn(TaskSpec spec) {
        if (spec instanceof PlaceDiscSpec s && s.targetLocation() != null) {
            return s.targetLocation().column();
        }
        return spec instanceof RotateDrumSpec s ? s.targetColumn() : null;
    }

    private Integer targetLayer(TaskSpec spec) {
        if (spec instanceof PlaceDiscSpec s && s.targetLocation() != null) {
            return s.targetLocation().layer();
        }
        return spec instanceof MoveRobotArmSpec s ? s.targetLayer() : null;
    }

    private Integer targetSlot(TaskSpec spec) {
        if (spec instanceof PlaceDiscSpec s && s.targetLocation() != null) {
            return s.targetLocation().slot();
        }
        return spec instanceof MoveRobotArmSpec s ? s.targetSlot() : null;
    }

    private Integer targetDiscIndex(TaskSpec spec) {
        return spec instanceof PlaceDiscSpec s && s.targetLocation() != null
                ? s.targetLocation().discIndex() : null;
    }

    private DiscId toDiscId(Long id) {
        return id == null ? null : DiscId.builder().value(id).build();
    }

    private DriveId toDriveId(Long id) {
        return id == null ? null : DriveId.builder().value(id).build();
    }

    private MagazineId toMagazineId(Long id) {
        return id == null ? null : MagazineId.builder().value(id).build();
    }

    private DiscPosition toTarget(TaskPO po) {
        if (po.getTargetColumn() == null || po.getTargetLayer() == null
                || po.getTargetSlot() == null || po.getTargetDiscIndex() == null) {
            return null;
        }
        return DiscPosition.builder()
                .column(po.getTargetColumn())
                .layer(po.getTargetLayer())
                .slot(po.getTargetSlot())
                .discIndex(po.getTargetDiscIndex())
                .build();
    }
}
