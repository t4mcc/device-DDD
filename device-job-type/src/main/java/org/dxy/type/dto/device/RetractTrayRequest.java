package org.dxy.type.dto.device;

/** 收回光驱抽片请求 */
public record RetractTrayRequest(Long deviceId, Long driveId) {
}
