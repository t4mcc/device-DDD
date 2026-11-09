package org.dxy.cases.port.in.command;

import org.dxy.domain.command.strategy.CreateOperationStrategyCommand;
import org.dxy.domain.command.strategy.UpdateOperationStrategyCommand;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.id.BucketId;
import org.dxy.domain.model.vo.id.StrategyId;

import java.util.List;
import java.util.Optional;

public interface OperationStrategyUseCase {

    StrategyId create(CreateOperationStrategyCommand command);

    void update(UpdateOperationStrategyCommand command);

    OperationStrategy get(StrategyId strategyId);

    /** 按文件桶查询策略；桶尚未配置策略时为空。 */
    Optional<OperationStrategy> findByBucket(BucketId bucketId);

    List<OperationStrategy> list();
}
