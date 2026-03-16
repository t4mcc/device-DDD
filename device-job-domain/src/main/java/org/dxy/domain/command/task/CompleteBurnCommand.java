package org.dxy.domain.command.task;

import org.dxy.domain.model.vo.TaskId;

/**
 * @ description: 完成刻录命令
 * @ author: dxy
 * @ createTime: 2026/3/16 23:00
 */
public record CompleteBurnCommand(
        TaskId taskId
) {
}