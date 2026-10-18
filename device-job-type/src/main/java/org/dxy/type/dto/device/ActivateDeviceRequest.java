package org.dxy.type.dto.device;

/** 设备激活/停用请求 */
public record ActivateDeviceRequest(Long deviceId, Boolean activated) {
}
