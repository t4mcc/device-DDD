package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.id.StrategyId;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OperationStrategyRepository {

    Optional<OperationStrategy> findById(StrategyId strategyId);

    List<OperationStrategy> findAll();

    List<OperationStrategy> findDueBurn(LocalDateTime now);

    List<OperationStrategy> findDueClean(LocalDateTime now);

    void save(OperationStrategy strategy);

    /** 更新下一次刻录/清理触发时间（调度状态，不属于聚合业务字段）。 */
    void updateNextRuns(StrategyId strategyId, LocalDateTime burnNextRunAt, LocalDateTime cleanNextRunAt);

    void markBurnRun(StrategyId strategyId, LocalDateTime nextRunAt);

    void markCleanRun(StrategyId strategyId, LocalDateTime nextRunAt);
}
