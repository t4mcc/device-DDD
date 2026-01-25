package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 任务失败命令 - 任务执行过程中发生不可恢复错误，执行失败
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record FailTaskCommand(
        TaskId taskId,
        String errorMessage,
        String errorCode
) {
}