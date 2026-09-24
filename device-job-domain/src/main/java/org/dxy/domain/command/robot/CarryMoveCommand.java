package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：机械手携带移动
 */
@Builder
public record CarryMoveCommand(
        TaskId taskId,
        RobotId robotId,
        Integer targetZ
) implements Command {
}
