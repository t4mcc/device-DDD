package org.dxy.domain.event.transport;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.JobId;

@Builder
public record TransportJobFailedEvent(
        JobId jobId,
        String jobType,
        DiscId discId,
        Location source,
        Location target,
        boolean retryable,
        int retryCount,
        String errorCode,
        String errorMessage
) implements DomainEvent {
}
