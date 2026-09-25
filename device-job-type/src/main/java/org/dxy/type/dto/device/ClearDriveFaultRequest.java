package org.dxy.type.dto.device;

/** 清除光驱故障请求 */
public record ClearDriveFaultRequest(Long deviceId, Long driveId) {
}
