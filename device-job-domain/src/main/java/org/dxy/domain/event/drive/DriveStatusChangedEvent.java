package org.dxy.domain.event.drive;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.DriveStatus;

@Builder
public record DriveStatusChangedEvent(
        Long deviceId,
        DriveId driveId,
        DriveStatus oldStatus,
        DriveStatus newStatus
) implements DomainEvent {
}
