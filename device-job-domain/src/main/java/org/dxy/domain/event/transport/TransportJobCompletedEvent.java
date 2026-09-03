package org.dxy.domain.event.transport;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.JobId;
import org.dxy.type.constant.JobType;

@Builder
public record TransportJobCompletedEvent(
        JobId jobId,
        JobType jobType,
        DiscId discId,
        Location source,
        Location target,
        Long correlationId
) implements DomainEvent {
}
