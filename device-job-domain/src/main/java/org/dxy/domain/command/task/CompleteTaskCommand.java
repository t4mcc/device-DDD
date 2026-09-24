package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：完成任务
 */
@Builder
public record CompleteTaskCommand(
        TaskId taskId,
        String result
) implements Command {
}
