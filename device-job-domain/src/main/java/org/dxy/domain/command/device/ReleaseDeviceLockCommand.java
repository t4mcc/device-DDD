package org.dxy.domain.command.device;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record ReleaseDeviceLockCommand(
        TaskId taskId
) implements Command {
}
