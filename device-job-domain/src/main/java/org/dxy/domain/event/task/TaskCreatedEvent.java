package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.constant.TaskType;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 任务创建事件 - 任务实体被创建，进入系统，但尚未参与调度
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record TaskCreatedEvent(
        TaskId taskId,
        String taskName,
        TaskType taskType
) implements DomainEvent {
}
