package org.dxy.type.vo;

import lombok.Builder;

/** 光盘状态视图 */
@Builder
public record DiscStatusVO(
        Long discId,
        String discCode,
        String status,
        String currentLocation,
        Long currentDriveId
) {
}
