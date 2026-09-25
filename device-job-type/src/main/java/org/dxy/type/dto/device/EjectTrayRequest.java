package org.dxy.type.dto.device;

/** 弹出光驱抽片请求 */
public record EjectTrayRequest(Long deviceId, Long driveId) {
}
