package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;

/** 命令：机械手归位到安全原点（维护/复位，携带光盘时禁止）；机械手由 deviceId 标识 */
@Builder
public record HomeRobotArmCommand(
        DeviceId deviceId
) implements Command {
}
