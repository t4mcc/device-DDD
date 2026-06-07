package org.dxy.domain.command.task;

import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;
import lombok.Builder;

@Builder
public record FailDeviceConfigCommand(
        TaskId taskId,
        String errorCode,
        String errorReason
) implements Command {
}
