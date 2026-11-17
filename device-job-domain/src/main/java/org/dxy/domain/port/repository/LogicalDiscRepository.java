package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.StrategyId;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface LogicalDiscRepository extends BaseRepository<LogicalDisc, LogicalDiscId> {

    /** 读取并锁定逻辑盘行，供刻录编排事务使用。 */
    Optional<LogicalDisc> getByIdForUpdate(LogicalDiscId logicalDiscId);

    /** 读取并锁定指定策略下全部 OPEN 逻辑盘，结果按 ID 升序。 */
    List<LogicalDisc> listOpenForUpdate(StrategyId strategyId);

    List<LogicalDisc> listByStatus(LogicalDiscStatus status);

    List<LogicalDisc> listByStrategyIdAndStatus(StrategyId strategyId, LogicalDiscStatus status);

    /** 策略是否已经产生过逻辑盘；用于判断策略配置是否已冻结。 */
    boolean existsByStrategyId(StrategyId strategyId);

    List<LogicalDisc> list();

    /** 已绑定物理光盘的 ID 集合，选盘时排除。 */
    Set<Long> listBoundDiscIds();

}
