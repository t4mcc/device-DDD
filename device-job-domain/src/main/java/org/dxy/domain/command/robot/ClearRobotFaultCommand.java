package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.RobotId;

/** 命令：清除机械手故障（FAULT → IDLE） */
@Builder
public record ClearRobotFaultCommand(
        RobotId robotId
) implements Command {
}
