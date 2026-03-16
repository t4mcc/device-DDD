package org.dxy.domain.command.task;

import org.dxy.domain.model.vo.TaskId;

/**
 * @ description: 还盘命令
 * @ author: dxy
 * @ createTime: 2026/3/16 23:02
 */
public record ReturnDiscCommand(
        TaskId taskId
) {
}