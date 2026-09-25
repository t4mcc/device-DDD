package org.dxy.type.dto.device;

/** 注册设备请求 */
public record RegisterDeviceRequest(Long deviceId, String ip, Integer port) {
}
