package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record TaskPausedEvent(
        TaskId taskId,
        String reason
) implements DomainEvent {
}
