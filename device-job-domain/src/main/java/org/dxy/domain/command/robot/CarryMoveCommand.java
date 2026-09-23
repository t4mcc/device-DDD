package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record CarryMoveCommand(
        TaskId taskId,
        RobotId robotId,
        Integer targetZ
) implements Command {
}
