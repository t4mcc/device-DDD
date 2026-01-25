package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 任务取消事件 - 任务在未完成前被取消（人工或系统策略）
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record TaskCancelledEvent(
        TaskId taskId,
        String cancelReason
) implements DomainEvent {
}