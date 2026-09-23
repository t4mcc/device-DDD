package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record CompleteTaskCommand(
        TaskId taskId,
        String result
) implements Command {
}
