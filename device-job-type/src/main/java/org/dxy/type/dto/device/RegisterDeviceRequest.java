package org.dxy.type.dto.device;

/** 注册设备请求（driveCount 缺省 4；seedResources 缺省 true） */
public record RegisterDeviceRequest(Long deviceId, String ip, Integer port, Integer driveCount, Boolean seedResources) {
}
