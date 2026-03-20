package org.dxy.domain.event.resource;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

import java.io.Serializable;

@Builder
public record ResourceAssignedEvent(
        TaskId taskId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
