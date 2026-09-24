package org.dxy.domain.event.disc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/**
 * 领域事件：光盘已绑定到任务（源位置快照）
 */
@Builder
public record DiscBoundEvent(
        TaskId taskId,
        DiscId discId,
        DiscPosition sourceLocation,
        LocalDateTime boundTime
) implements DomainEvent {
}
