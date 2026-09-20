package org.dxy.domain.event.disc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
public record DiscAssignedEvent(
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
