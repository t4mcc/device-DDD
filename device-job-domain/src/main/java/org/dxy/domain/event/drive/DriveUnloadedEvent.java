package org.dxy.domain.event.drive;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record DriveUnloadedEvent(
        DriveId driveId,
        TaskId taskId
) implements DomainEvent {
}
