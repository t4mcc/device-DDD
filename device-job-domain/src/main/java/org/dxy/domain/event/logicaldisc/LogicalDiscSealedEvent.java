package org.dxy.domain.event.logicaldisc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.time.LocalDateTime;

/**
 * 领域事件：逻辑盘已封盘，数据冻结，等待刻录。
 */
@Builder
public record LogicalDiscSealedEvent(
        LogicalDiscId logicalDiscId,
        long capacityBytes,
        long usedBytes,
        LocalDateTime sealedTime
) implements DomainEvent {
}
