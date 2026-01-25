package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 启动任务命令 - 任务已占用资源并开始执行
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record StartTaskCommand(
        TaskId taskId
) {
}