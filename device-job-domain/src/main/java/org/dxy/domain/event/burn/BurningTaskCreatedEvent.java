package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;

@Builder
public record BurningTaskCreatedEvent(
        TaskId taskId
) implements DomainEvent {
}
