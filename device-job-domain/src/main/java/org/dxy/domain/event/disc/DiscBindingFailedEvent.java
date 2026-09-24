package org.dxy.domain.event.disc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：光盘绑定失败
 */
@Builder
public record DiscBindingFailedEvent(
        TaskId taskId,
        DiscId discId,
        String errorCode,
        String reason
) implements DomainEvent {
}
