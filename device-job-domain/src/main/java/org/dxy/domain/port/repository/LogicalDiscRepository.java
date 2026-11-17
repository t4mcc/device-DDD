package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.StrategyId;

import java.util.List;
import java.util.Set;

public interface LogicalDiscRepository extends BaseRepository<LogicalDisc, LogicalDiscId> {

    List<LogicalDisc> listByStatus(LogicalDiscStatus status);

    List<LogicalDisc> listByStrategyIdAndStatus(StrategyId strategyId, LogicalDiscStatus status);

    /** 策略是否已经产生过逻辑盘；用于判断策略配置是否已冻结。 */
    boolean existsByStrategyId(StrategyId strategyId);

    /** 已绑定物理光盘的 ID 集合，选盘时排除。 */
    Set<Long> listBoundDiscIds();

}
