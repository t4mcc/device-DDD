package org.dxy.type.vo;

import lombok.Builder;

/** 机械手状态视图 */
@Builder
public record RobotStatusVO(
        Long deviceId,
        String status,
        Long carryingDiscId,
        Integer zPosition
) {
}
