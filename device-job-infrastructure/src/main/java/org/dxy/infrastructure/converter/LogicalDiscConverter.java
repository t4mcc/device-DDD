package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.vo.BurnMode;
import org.dxy.domain.model.vo.CleanMode;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.StrategyId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.po.LogicalDiscPO;
import org.springframework.stereotype.Component;

/**
 * 转换器：LogicalDisc 聚合与逻辑盘持久化对象。
 */
@Component
public class LogicalDiscConverter {

    public LogicalDiscPO toPO(LogicalDisc logicalDisc) {
        return LogicalDiscPO.builder()
                .id(logicalDisc.getLogicalDiscId().value())
                .strategyId(logicalDisc.getStrategyId() != null ? logicalDisc.getStrategyId().value() : null)
                .deviceId(logicalDisc.getDeviceId() != null ? logicalDisc.getDeviceId().value() : null)
                .discModel(logicalDisc.getDiscModel() != null ? logicalDisc.getDiscModel().getModel() : null)
                .burnMode(logicalDisc.getBurnMode() != null ? logicalDisc.getBurnMode().name() : null)
                .cleanMode(logicalDisc.getCleanMode() != null ? logicalDisc.getCleanMode().name() : null)
                .migrateReturnMode(logicalDisc.getMigrateReturnMode() != null
                        ? logicalDisc.getMigrateReturnMode().name() : null)
                .capacityBytes(logicalDisc.getCapacityBytes())
                .usedBytes(logicalDisc.getUsedBytes())
                .fileCount(logicalDisc.getFileCount())
                .status(logicalDisc.getStatus() != null ? logicalDisc.getStatus().name() : null)
                .discId(logicalDisc.getDiscId() != null ? logicalDisc.getDiscId().value() : null)
                .burnTaskId(logicalDisc.getBurnTaskId() != null ? logicalDisc.getBurnTaskId().value() : null)
                .errorCode(logicalDisc.getErrorCode())
                .errorReason(logicalDisc.getErrorReason())
                .build();
    }

    public LogicalDisc toDomain(LogicalDiscPO po) {
        if (po == null) {
            return null;
        }
        return LogicalDisc.load(
                LogicalDiscId.builder().value(po.getId()).build(),
                po.getCapacityBytes() != null ? po.getCapacityBytes() : 0L,
                po.getUsedBytes() != null ? po.getUsedBytes() : 0L,
                po.getFileCount() != null ? po.getFileCount() : 0,
                po.getStatus() != null ? LogicalDiscStatus.valueOf(po.getStatus()) : LogicalDiscStatus.OPEN,
                po.getDiscId() != null ? DiscId.builder().value(po.getDiscId()).build() : null,
                po.getBurnTaskId() != null ? TaskId.builder().value(po.getBurnTaskId()).build() : null,
                po.getErrorCode(),
                po.getErrorReason(),
                po.getStrategyId() != null ? StrategyId.builder().value(po.getStrategyId()).build() : null,
                po.getDeviceId() != null ? DeviceId.builder().value(po.getDeviceId()).build() : null,
                DiscModel.fromModelOrNull(po.getDiscModel()),
                po.getBurnMode() != null ? BurnMode.valueOf(po.getBurnMode()) : null,
                po.getCleanMode() != null ? CleanMode.valueOf(po.getCleanMode()) : null,
                po.getMigrateReturnMode() != null ? MigrateReturnMode.valueOf(po.getMigrateReturnMode()) : null
        );
    }
}
