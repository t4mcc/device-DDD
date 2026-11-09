package org.dxy.cases.port.in.command;

import org.dxy.domain.command.strategy.CreateOperationStrategyCommand;
import org.dxy.domain.command.strategy.UpdateOperationStrategyCommand;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.StrategyId;

import java.util.List;

public interface OperationStrategyUseCase {

    StrategyId create(CreateOperationStrategyCommand command);

    void update(UpdateOperationStrategyCommand command);

    OperationStrategy get(StrategyId strategyId);

    List<OperationStrategy> list();

    void bindMagazine(StrategyId strategyId, MagazineId magazineId);

    void unbindMagazine(StrategyId strategyId, MagazineId magazineId);

    List<MagazineId> listMagazines(StrategyId strategyId);
}
