package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;

/**
 * 命令：登记机械手故障（外部 DiscMoveFailed 事实）；机械手由 deviceId 标识
 */
@Builder
public record MarkRobotFaultCommand(
        DeviceId deviceId,
        String reason
) implements Command {
}
