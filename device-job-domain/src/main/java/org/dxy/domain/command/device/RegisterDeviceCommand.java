package org.dxy.domain.command.device;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;

/**
 * 命令：注册设备。
 * <p>型号不在此传入：注册流程先从 PLC 读取型号，再按型号的默认配置建档
 * （设备 + 机械手 + 光驱 + 盘匣/光盘台账）。</p>
 */
@Builder
public record RegisterDeviceCommand(
        /** 设备ID（添加时为空，由应用层生成） */
        DeviceId deviceId,
        /** 设备名称（展示用，不进入设备聚合） */
        String deviceName,
        /** 设备 IP（PLC 通信地址） */
        String ip,
        /** 设备端口 */
        Integer port
) implements Command {
}
