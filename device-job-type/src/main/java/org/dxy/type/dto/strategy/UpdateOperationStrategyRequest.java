package org.dxy.type.dto.strategy;

public record UpdateOperationStrategyRequest(
        String burnMode,
        String burnCron,
        String cleanMode,
        String cleanCron,
        String migrateReturnMode
) {
}
