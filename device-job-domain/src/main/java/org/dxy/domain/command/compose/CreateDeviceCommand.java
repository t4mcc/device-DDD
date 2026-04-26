package org.dxy.domain.command.compose;

import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;

public record CreateDeviceCommand(
        TaskId taskId
) implements Command {
}
