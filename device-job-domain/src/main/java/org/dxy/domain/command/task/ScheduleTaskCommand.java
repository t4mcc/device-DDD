package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 调度任务命令 - 任务进入调度队列，等待资源分配
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record ScheduleTaskCommand(
        TaskId taskId,
        Integer priority
) {
}