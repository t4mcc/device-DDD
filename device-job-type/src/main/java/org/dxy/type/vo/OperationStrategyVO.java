package org.dxy.type.vo;

import lombok.Builder;

import java.util.Set;

@Builder
public record OperationStrategyVO(
        Long strategyId,
        Long bucketId,
        Long deviceId,
        String discModel,
        Set<Long> magazineIds,
        String burnMode,
        String burnCron,
        String cleanMode,
        String cleanCron,
        String migrateReturnMode
) {
}
