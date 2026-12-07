package org.dxy.type.vo;

import lombok.Builder;

/** 光盘盘面视图。 */
@Builder
public record DiscSideVO(
        Long discSideId,
        String side,
        Long capacity,
        Long usableCapacity,
        Long usedCapacity,
        String status,
        Boolean disabled
) {
}
