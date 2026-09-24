package org.dxy.domain.event.disc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;

/**
 * 领域事件：异常光盘已人工恢复
 */
@Builder
public record DiscRecoveredEvent(
        DiscId discId,
        DiscPosition location,
        String handler
) implements DomainEvent {
}
