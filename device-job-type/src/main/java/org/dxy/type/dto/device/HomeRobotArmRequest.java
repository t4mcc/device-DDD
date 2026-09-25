package org.dxy.type.dto.device;

/** 机械手归位请求 */
public record HomeRobotArmRequest(Long deviceId, Long robotId) {
}
