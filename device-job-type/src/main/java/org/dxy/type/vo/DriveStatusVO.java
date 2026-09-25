package org.dxy.type.vo;

import lombok.Builder;

/** 光驱状态视图 */
@Builder
public record DriveStatusVO(
        Long deviceId,
        Long driveId,
        String status,
        Long currentDiscId,
        String trayState
) {
}
