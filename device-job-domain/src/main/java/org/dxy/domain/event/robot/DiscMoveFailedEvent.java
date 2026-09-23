package org.dxy.domain.event.robot;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record DiscMoveFailedEvent(
        Long deviceId,
        TaskId taskId,
        DiscId discId,
        String errorCode,
        String reason
) implements DomainEvent {
}
