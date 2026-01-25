package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 取消任务命令 - 任务在未完成前被取消（人工或系统策略）
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record CancelTaskCommand(
        TaskId taskId,
        String cancelReason
) {
}