package org.dxy.type.dto.task;

import org.dxy.type.constant.TaskType;

public record DeviceActionTaskRequest(
        TaskType taskType,
        Long deviceId,
        Long magazineId,
        Long discId,
        Long driveId,
        Integer targetColumn,
        Integer targetLayer,
        Integer targetSlot,
        Integer targetDiscIndex
) {
}
