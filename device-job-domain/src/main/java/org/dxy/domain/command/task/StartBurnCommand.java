package org.dxy.domain.command.task;

import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.TaskId;

/**
 * @ description: 开始刻录命令
 * @ author: dxy
 * @ createTime: 2026/3/16 22:59
 */
public record StartBurnCommand(
        TaskId taskId
) implements Command {
}