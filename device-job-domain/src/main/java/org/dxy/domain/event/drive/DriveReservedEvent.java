package org.dxy.domain.event.drive;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
public record DriveReservedEvent(
        DriveId driveId
) implements DomainEvent {
}
