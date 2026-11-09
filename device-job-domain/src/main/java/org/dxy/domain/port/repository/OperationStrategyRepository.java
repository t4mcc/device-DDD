package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.id.BucketId;
import org.dxy.domain.model.vo.id.StrategyId;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OperationStrategyRepository {

    Optional<OperationStrategy> findById(StrategyId strategyId);

    /** 读取并锁定策略行，供策略冻结校验与逻辑盘创建使用。 */
    Optional<OperationStrategy> findByIdForUpdate(StrategyId strategyId);

    /** 按文件桶读取策略；桶与策略 1:1。 */
    Optional<OperationStrategy> findByBucketId(BucketId bucketId);

    boolean existsByBucketId(BucketId bucketId);

    List<OperationStrategy> findAll();

    List<OperationStrategy> findDueBurn(LocalDateTime now);

    List<OperationStrategy> findDueClean(LocalDateTime now);

    void save(OperationStrategy strategy);

    /** 更新下一次刻录/清理触发时间（调度状态，不属于聚合业务字段）。 */
    void updateNextRuns(StrategyId strategyId, LocalDateTime burnNextRunAt, LocalDateTime cleanNextRunAt);

    void markBurnRun(StrategyId strategyId, LocalDateTime nextRunAt);

    void markCleanRun(StrategyId strategyId, LocalDateTime nextRunAt);
}
