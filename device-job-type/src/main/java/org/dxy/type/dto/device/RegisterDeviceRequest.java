package org.dxy.type.dto.device;

/**
 * 注册设备请求。
 * <p>型号由 PLC 返回，光驱数/布局等基础信息随型号配置生成，均无需前端传入。</p>
 */
public record RegisterDeviceRequest(
        /** 设备ID（可选，为空时后端默认 1） */
        Long deviceId,
        /** 设备 IP（PLC 通信地址） */
        String ip,
        /** 设备端口 */
        Integer port
) {
}
