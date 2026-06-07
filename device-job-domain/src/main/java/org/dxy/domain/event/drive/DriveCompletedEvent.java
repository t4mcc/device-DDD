package org.dxy.domain.event.drive;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

@Builder
public record DriveCompletedEvent(
        DriveId driveId,
        DiscId discId,
        TaskId taskId,
        TaskType taskType
) implements DomainEvent {
}
