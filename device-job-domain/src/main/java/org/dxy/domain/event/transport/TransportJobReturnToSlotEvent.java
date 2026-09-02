package org.dxy.domain.event.transport;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.JobId;

@Builder
public record TransportJobReturnToSlotEvent(
        JobId jobId,
        String jobType,
        DiscId discId,
        Location source,
        Location target
) implements DomainEvent {
}
