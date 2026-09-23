package org.dxy.domain.event.disc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

@Builder
public record DiscBoundEvent(
        TaskId taskId,
        DiscId discId,
        DiscPosition sourceLocation,
        LocalDateTime boundTime
) implements DomainEvent {
}
