package org.dxy.type.vo;

import lombok.Builder;

@Builder
public record OperationStrategyVO(
        Long strategyId,
        Long deviceId,
        String discModel,
        String burnMode,
        String burnCron,
        String cleanMode,
        String cleanCron,
        String migrateReturnMode
) {
}
