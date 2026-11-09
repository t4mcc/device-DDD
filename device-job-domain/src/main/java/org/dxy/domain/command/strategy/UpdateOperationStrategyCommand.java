package org.dxy.domain.command.strategy;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.BurnMode;
import org.dxy.domain.model.vo.CleanMode;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.StrategyId;

import java.util.Set;

@Builder
public record UpdateOperationStrategyCommand(
        StrategyId strategyId,
        Set<MagazineId> magazineIds,
        BurnMode burnMode,
        String burnCron,
        CleanMode cleanMode,
        String cleanCron,
        MigrateReturnMode migrateReturnMode
) implements Command {
}
