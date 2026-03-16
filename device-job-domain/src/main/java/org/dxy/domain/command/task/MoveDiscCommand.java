package org.dxy.domain.command.task;

import org.dxy.domain.model.vo.TaskId;

/**
 * @ description: 移盘命令
 * @ author: dxy
 * @ createTime: 2026/3/16 22:58
 */
public record MoveDiscCommand(
        TaskId taskId
) {
}