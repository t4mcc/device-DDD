package org.dxy.type.dto.device;

/** 机械手移动到指定盘匣请求（layer/slot 均 1 基） */
public record MoveRobotArmRequest(
        /** 设备ID */
        Long deviceId,
        /** 机械手ID */
        Long robotId,
        /** 目标层（1 基） */
        Integer layer,
        /** 目标盘匣（1 基，同层自上而下） */
        Integer slot
) {
}
