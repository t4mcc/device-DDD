package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record FindAvailableDiscAndDriveCommand(
        TaskId taskId,
        DeviceId deviceId
) implements Command {
}
