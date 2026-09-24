package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：单纯移动任务已创建
 */
@Builder
public record MoveTaskCreatedEvent(
        TaskId taskId,
        String businessSource,
        DiscPosition sourceLocation,
        DiscPosition targetLocation
) implements DomainEvent {
}
