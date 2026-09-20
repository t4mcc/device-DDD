package org.dxy.domain.event.alarm;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record TaskTimeoutEvent(
        TaskId taskId,
        String timeoutType,
        long timeoutDuration
) implements DomainEvent {
}
