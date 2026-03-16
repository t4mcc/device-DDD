package org.dxy.domain.command.task;

import org.dxy.domain.model.vo.TaskId;

/**
 * @ description: 开始刻录任务命令
 * @ author: dxy
 * @ createTime: 2026/3/16 22:57
 */
public record StartBurnTaskCommand(
        TaskId taskId
) {
}