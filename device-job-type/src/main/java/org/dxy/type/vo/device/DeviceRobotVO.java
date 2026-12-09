package org.dxy.type.vo.device;

import lombok.Builder;

/**
 * 机械手节点。
 *
 * @param status         机械手状态
 * @param carryingDiscId 当前携带光盘标识；空手时为空
 */
@Builder
public record DeviceRobotVO(
        String status,
        Long carryingDiscId
) {
}
