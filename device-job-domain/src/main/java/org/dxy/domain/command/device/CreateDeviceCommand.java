package org.dxy.domain.command.device;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;

/**
 * 命令：添加设备。
 * <p>设备 ID 由应用层生成；型号由 PLC 返回，设备名称仅作为展示元数据。</p>
 */
@Builder
public record CreateDeviceCommand(
        /** 设备ID（为空时由应用层生成） */
        DeviceId deviceId,
        /** 设备名称（展示用，不进入设备聚合） */
        String deviceName,
        /** 设备 IP（PLC 通信地址） */
        String ip,
        /** 设备端口 */
        Integer port
) implements Command {
}
