package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 任务重试请求事件 - 系统或人工请求对失败任务进行重试
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record TaskRetryRequestedEvent(
        TaskId taskId,
        String retryReason,
        Integer maxRetryCount
) implements DomainEvent {
}