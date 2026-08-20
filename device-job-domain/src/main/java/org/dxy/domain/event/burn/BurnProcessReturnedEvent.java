package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.ProcessId;

@Builder
public record BurnProcessReturnedEvent(
        ProcessId processId
) implements DomainEvent {
}
