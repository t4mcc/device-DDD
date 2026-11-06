package org.dxy.domain.event.logicaldisc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：逻辑盘已绑定物理盘并创建刻录任务。
 */
@Builder
public record LogicalDiscBurnStartedEvent(
        LogicalDiscId logicalDiscId,
        DiscId discId,
        TaskId taskId
) implements DomainEvent {
}
