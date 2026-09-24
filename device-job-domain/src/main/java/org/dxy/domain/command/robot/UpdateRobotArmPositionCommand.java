package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.RobotId;

/**
 * 命令：更新机械手 Z 轴位置（外部 DiscMoved 事实）
 */
@Builder
public record UpdateRobotArmPositionCommand(
        RobotId robotId,
        Integer zPosition
) implements Command {
}
