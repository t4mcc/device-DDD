package org.dxy.domain.event.drive;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：光驱预留失败
 */
@Builder
public record DriveReservationFailedEvent(
        TaskId taskId,
        DeviceId deviceId,
        DriveId driveId,
        String errorCode,
        String reason
) implements DomainEvent {
}
