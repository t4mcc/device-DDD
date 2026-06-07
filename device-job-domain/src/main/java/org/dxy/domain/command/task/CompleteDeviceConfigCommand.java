package org.dxy.domain.command.task;

import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import lombok.Builder;

@Builder
public record CompleteDeviceConfigCommand(
        TaskId taskId,
        DeviceId deviceId
) implements Command {
}
