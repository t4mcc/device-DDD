package org.dxy.domain.event.robot;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record DiscMoveStartedEvent(
        Long deviceId,
        TaskId taskId,
        DiscId discId,
        Integer targetZ
) implements DomainEvent {
}
