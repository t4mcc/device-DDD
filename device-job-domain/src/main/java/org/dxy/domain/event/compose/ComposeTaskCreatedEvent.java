package org.dxy.domain.event.compose;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

/**
 * @ description: 综合任务创建事件
 * @ author: dxy
 */
@Builder
public record ComposeTaskCreatedEvent(
        TaskId taskId,
        TaskType taskType
) implements DomainEvent {
}
