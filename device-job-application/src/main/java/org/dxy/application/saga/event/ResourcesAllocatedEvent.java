package org.dxy.application.saga.event;

import lombok.Builder;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

@Builder
public record ResourcesAllocatedEvent(
        TaskId taskId,
        DiscId discId,
        DriveId driveId,
        TaskType taskType
) {
}
