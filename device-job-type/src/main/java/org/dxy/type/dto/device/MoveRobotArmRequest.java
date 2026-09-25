package org.dxy.type.dto.device;

/** 机械手移动到指定层请求（layer 1 基） */
public record MoveRobotArmRequest(
        /** 设备ID */
        Long deviceId,
        /** 机械手ID */
        Long robotId,
        /** 目标层（1 基） */
        Integer layer
) {
}
