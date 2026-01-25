package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 任务启动事件 - 任务已占用资源并开始执行
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record TaskStartedEvent(
        TaskId taskId
) implements DomainEvent {
}