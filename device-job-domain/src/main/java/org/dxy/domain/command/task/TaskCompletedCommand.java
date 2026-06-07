package org.dxy.domain.command.task;

import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;
import lombok.Builder;

@Builder
public record TaskCompletedCommand(
        TaskId taskId,
        TaskType taskType
) implements Command {
}
