package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record BurnTaskCreatedEvent(
        TaskId taskId
) implements DomainEvent {
}
