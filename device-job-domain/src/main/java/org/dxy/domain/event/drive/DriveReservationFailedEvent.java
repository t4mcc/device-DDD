package org.dxy.domain.event.drive;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
public record DriveReservationFailedEvent(
        DriveId driveId,
        String errorCode,
        String reason
) implements DomainEvent {
}
