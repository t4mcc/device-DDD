package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;

/** 命令：清除机械手故障（FAULT → IDLE）；机械手由 deviceId 标识 */
@Builder
public record ClearRobotFaultCommand(
        DeviceId deviceId
) implements Command {
}
