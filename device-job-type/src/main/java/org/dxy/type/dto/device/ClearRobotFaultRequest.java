package org.dxy.type.dto.device;

/** 清除机械手故障请求 */
public record ClearRobotFaultRequest(Long deviceId, Long robotId) {
}
