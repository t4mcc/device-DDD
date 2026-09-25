package org.dxy.domain.command.device;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;

/** 命令：注册设备（注册时创建默认光驱/机械手，并可播种盘匣/光盘台账） */
@Builder
public record RegisterDeviceCommand(
        DeviceId deviceId,
        String ip,
        Integer port,
        Integer driveCount,
        Boolean seedResources
) implements Command {
}
