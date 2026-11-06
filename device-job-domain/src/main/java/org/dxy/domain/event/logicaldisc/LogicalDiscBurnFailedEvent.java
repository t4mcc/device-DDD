package org.dxy.domain.event.logicaldisc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：逻辑盘刻录失败或取消。
 */
@Builder
public record LogicalDiscBurnFailedEvent(
        LogicalDiscId logicalDiscId,
        TaskId taskId,
        String errorCode,
        String errorReason
) implements DomainEvent {
}
