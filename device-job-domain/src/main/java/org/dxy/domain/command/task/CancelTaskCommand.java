package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：取消任务
 */
@Builder
public record CancelTaskCommand(
        TaskId taskId,
        String reason
) implements Command {
}
