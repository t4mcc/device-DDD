package org.dxy.type.vo;

import lombok.Builder;

/**
 * 逻辑盘只读视图。
 */
@Builder
public record LogicalDiscVO(
        Long logicalDiscId,
        Long strategyId,
        String status,
        long capacityBytes,
        long usedBytes,
        int fileCount,
        Long discId,
        Long burnTaskId,
        String errorCode,
        String errorReason
) {
}
