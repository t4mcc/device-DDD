package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.TaskType;

/**
 * 领域事件：显式指定的光盘与光驱已分配
 */
@Builder
public record DiscAndDriveAssignedEvent(
        TaskId taskId,
        TaskType taskType,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
