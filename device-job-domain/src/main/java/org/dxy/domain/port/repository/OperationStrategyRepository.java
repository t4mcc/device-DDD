package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.id.BucketId;
import org.dxy.domain.model.vo.id.StrategyId;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OperationStrategyRepository extends BaseRepository<OperationStrategy, StrategyId> {

    /** 按文件桶读取策略；桶与策略 1:1。 */
    Optional<OperationStrategy> getOneByBucketId(BucketId bucketId);

    boolean existsByBucketId(BucketId bucketId);

    List<OperationStrategy> listDueBurn(LocalDateTime now);

    List<OperationStrategy> listDueClean(LocalDateTime now);

    /** 更新下一次刻录/清理触发时间（调度状态，不属于聚合业务字段）。 */
    void updateNextRuns(StrategyId strategyId, LocalDateTime burnNextRunAt, LocalDateTime cleanNextRunAt);

    void markBurnRun(StrategyId strategyId, LocalDateTime nextRunAt);

    void markCleanRun(StrategyId strategyId, LocalDateTime nextRunAt);

    /** 保存策略并同步其盘匣绑定。 */
    boolean saveWithBindings(OperationStrategy strategy);

    /** 删除策略并清理盘匣绑定。 */
    boolean removeWithBindings(StrategyId strategyId);

    /** 批量删除策略并清理盘匣绑定。 */
    boolean removeBatchWithBindings(Collection<StrategyId> strategyIds);
}
