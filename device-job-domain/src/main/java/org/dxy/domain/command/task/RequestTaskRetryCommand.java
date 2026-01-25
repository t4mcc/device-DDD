package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 请求任务重试命令 - 系统或人工请求对失败任务进行重试
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record RequestTaskRetryCommand(
        TaskId taskId,
        String retryReason,
        Integer maxRetryCount
) {
}