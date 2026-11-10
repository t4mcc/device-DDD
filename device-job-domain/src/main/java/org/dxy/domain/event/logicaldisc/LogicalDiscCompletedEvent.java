package org.dxy.domain.event.logicaldisc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.time.LocalDateTime;

/**
 * 领域事件：逻辑盘刻录完成，生命周期结束，允许清理。
 */
@Builder
public record LogicalDiscCompletedEvent(
        LogicalDiscId logicalDiscId,
        LocalDateTime completedTime
) implements DomainEvent {
}
