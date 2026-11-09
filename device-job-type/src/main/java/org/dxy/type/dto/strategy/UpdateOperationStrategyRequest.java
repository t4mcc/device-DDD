package org.dxy.type.dto.strategy;

public record UpdateOperationStrategyRequest(
        java.util.Set<Long> magazineIds,
        String burnMode,
        String burnCron,
        String cleanMode,
        String cleanCron,
        String migrateReturnMode
) {
}
