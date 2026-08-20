package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ProcessId;

@Builder
public record BurnProcessStartedEvent(
        ProcessId processId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
