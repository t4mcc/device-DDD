package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Task;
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
 * 转换器：Task 聚合 ↔ TaskPO
 */
@Component
public class TaskConverter {

    public TaskPO toPO(Task task) {
        DiscPosition target = task.getTargetLocation();
        return TaskPO.builder()
                .id(task.getTaskId().value())
                .taskType(task.getTaskType() != null ? task.getTaskType().name() : null)
                .magazineId(task.getMagazineId() != null ? task.getMagazineId().value() : null)
                .discId(task.getDiscId() != null ? task.getDiscId().value() : null)
                .driveId(task.getDriveId() != null ? task.getDriveId().value() : null)
                .deviceId(task.getDeviceId() != null ? task.getDeviceId().value() : null)
                .targetColumn(target != null ? target.column() : null)
                .targetLayer(target != null ? target.layer() : null)
                .targetSlot(target != null ? target.slot() : null)
                .targetDiscIndex(target != null ? target.discIndex() : null)
                .status(task.getStatus() != null ? task.getStatus().name() : null)
                .errorCode(task.getErrorCode())
                .errorReason(task.getErrorReason())
                .build();
    }

    public Task toDomain(TaskPO po) {
        if (po == null) {
            return null;
        }
        DiscPosition target = po.getTargetColumn() == null ? null
                : DiscPosition.builder().column(po.getTargetColumn()).layer(po.getTargetLayer())
                .slot(po.getTargetSlot()).discIndex(po.getTargetDiscIndex()).build();
        return Task.builder()
                .taskId(TaskId.builder().value(po.getId()).build())
                .taskType(po.getTaskType() != null ? TaskType.valueOf(po.getTaskType()) : null)
                .magazineId(po.getMagazineId() != null ? MagazineId.builder().value(po.getMagazineId()).build() : null)
                .discId(po.getDiscId() != null ? DiscId.builder().value(po.getDiscId()).build() : null)
                .driveId(po.getDriveId() != null ? DriveId.builder().value(po.getDriveId()).build() : null)
                .deviceId(po.getDeviceId() != null ? DeviceId.builder().value(po.getDeviceId()).build() : null)
                .targetLocation(target)
                .status(po.getStatus() != null ? TaskStatus.valueOf(po.getStatus()) : null)
                .errorCode(po.getErrorCode())
                .errorReason(po.getErrorReason())
                .build();
    }
}
