package org.dxy.domain.event.disc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;

@Builder
public record DiscAllocatedEvent(
        DiscId discId
) implements DomainEvent {
}
