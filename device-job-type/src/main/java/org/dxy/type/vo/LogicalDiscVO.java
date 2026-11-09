package org.dxy.type.vo;

import lombok.Builder;

/**
 * 逻辑盘只读视图。
 */
@Builder
public record LogicalDiscVO(
        Long logicalDiscId,
        Long strategyId,
        Long deviceId,
        String discModel,
        String burnMode,
        String cleanMode,
        String migrateReturnMode,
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
