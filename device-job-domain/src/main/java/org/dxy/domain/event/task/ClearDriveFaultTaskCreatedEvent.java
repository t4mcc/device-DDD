package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
public record ClearDriveFaultTaskCreatedEvent(
        TaskId taskId,
        DeviceId deviceId,
        DriveId driveId
) implements DomainEvent {
}
