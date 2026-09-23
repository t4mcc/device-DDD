package org.dxy.domain.event.disc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record DiscBindingFailedEvent(
        TaskId taskId,
        DiscId discId,
        String errorCode,
        String reason
) implements DomainEvent {
}
