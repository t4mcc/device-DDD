package org.dxy.domain.command.task;

import org.dxy.domain.model.vo.TaskId;

/**
 * @ description: 完成校验命令
 * @ author: dxy
 * @ createTime: 2026/3/16 23:01
 */
public record CompleteVerifyCommand(
        TaskId taskId
) {
}