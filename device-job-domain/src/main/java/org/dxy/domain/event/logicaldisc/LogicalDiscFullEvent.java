package org.dxy.domain.event.logicaldisc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.time.LocalDateTime;

/**
 * 领域事件：逻辑盘已封盘，等待选盘和刻录。
 */
@Builder
public record LogicalDiscFullEvent(
        LogicalDiscId logicalDiscId,
        long capacityBytes,
        long usedBytes,
        LocalDateTime sealedTime
) implements DomainEvent {
}
