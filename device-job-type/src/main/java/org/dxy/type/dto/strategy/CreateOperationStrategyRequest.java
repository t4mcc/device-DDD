package org.dxy.type.dto.strategy;

public record CreateOperationStrategyRequest(
        Long bucketId,
        Long deviceId,
        String discModel,
        java.util.Set<Long> magazineIds,
        String burnMode,
        String burnCron,
        String cleanMode,
        String cleanCron,
        String migrateReturnMode
) {
}
