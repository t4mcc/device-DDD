package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 任务调度事件 - 任务进入调度队列，等待资源分配
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record TaskScheduledEvent(
        TaskId taskId,
        Integer priority
) implements DomainEvent {
}