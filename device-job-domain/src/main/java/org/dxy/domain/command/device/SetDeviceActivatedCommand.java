package org.dxy.domain.command.device;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;

/** 命令：设置设备激活状态（激活/停用） */
@Builder
public record SetDeviceActivatedCommand(
        DeviceId deviceId,
        boolean activated
) implements Command {
}
