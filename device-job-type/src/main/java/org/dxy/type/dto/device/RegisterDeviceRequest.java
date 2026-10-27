package org.dxy.type.dto.device;

/**
 * 注册/添加设备请求。
 * <p>设备 ID 由应用层生成；型号由 PLC 返回，光驱数/布局等基础信息随型号配置生成，均无需前端传入。</p>
 */
public record RegisterDeviceRequest(
        /** 设备名称（展示用，不进入设备聚合） */
        String deviceName,
        /** 设备 IP（PLC 通信地址） */
        String ip,
        /** 设备端口 */
        Integer port
) {
}
