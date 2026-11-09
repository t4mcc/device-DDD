package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.BurnMode;
import org.dxy.domain.model.vo.CleanMode;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.StrategyId;
import org.dxy.type.po.OperationStrategyPO;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 转换器：OperationStrategy 聚合与持久化对象。
 */
@Component
public class OperationStrategyConverter {

    public OperationStrategyPO toPO(OperationStrategy strategy) {
        return OperationStrategyPO.builder()
                .id(strategy.getStrategyId().value())
                .deviceId(strategy.getDeviceId().value())
                .discModel(strategy.getDiscModel().getModel())
                .burnMode(strategy.getBurnMode() != null ? strategy.getBurnMode().name() : null)
                .burnCron(strategy.getBurnCron())
                .cleanMode(strategy.getCleanMode() != null ? strategy.getCleanMode().name() : null)
                .cleanCron(strategy.getCleanCron())
                .migrateReturnMode(strategy.getMigrateReturnMode() != null
                        ? strategy.getMigrateReturnMode().name() : null)
                .build();
    }

    public OperationStrategy toDomain(OperationStrategyPO po, Set<MagazineId> magazineIds) {
        if (po == null) {
            return null;
        }
        return OperationStrategy.load(
                StrategyId.builder().value(po.getId()).build(),
                DeviceId.builder().value(po.getDeviceId()).build(),
                DiscModel.fromModelOrNull(po.getDiscModel()),
                magazineIds,
                po.getBurnMode() != null ? BurnMode.valueOf(po.getBurnMode()) : BurnMode.MANUAL,
                po.getBurnCron(),
                po.getCleanMode() != null ? CleanMode.valueOf(po.getCleanMode()) : CleanMode.MANUAL,
                po.getCleanCron(),
                po.getMigrateReturnMode() != null
                        ? MigrateReturnMode.valueOf(po.getMigrateReturnMode()) : MigrateReturnMode.RETURN_DISC
        );
    }
}
