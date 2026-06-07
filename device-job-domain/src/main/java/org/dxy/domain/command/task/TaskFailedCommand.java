package org.dxy.domain.command.task;

import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;
import lombok.Builder;

@Builder
public record TaskFailedCommand(
        TaskId taskId,
        TaskType taskType,
        String errorCode,
        String errorReason
) implements Command {
}
