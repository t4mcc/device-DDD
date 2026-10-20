package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.id.DeviceId;

/**
 * 命令：更新机械手目标位置（外部 DiscMoved 事实）；机械手由 deviceId 标识
 */
@Builder
public record UpdateRobotArmPositionCommand(
        DeviceId deviceId,
        CarryTarget target
) implements Command {
}
