package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.DiscPosition;

@Builder
public record PlaceDiscTaskCreatedEvent(
        TaskId taskId,
        DeviceId deviceId,
        DiscId discId,
        DriveId driveId,
        DiscPosition targetLocation
) implements DomainEvent {
}
