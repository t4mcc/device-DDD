package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.RobotId;

/**
 * 命令：登记机械手故障（外部 DiscMoveFailed 事实）
 */
@Builder
public record MarkRobotFaultCommand(
        RobotId robotId,
        String reason
) implements Command {
}
