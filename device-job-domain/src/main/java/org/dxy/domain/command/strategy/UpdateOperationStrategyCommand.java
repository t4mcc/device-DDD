package org.dxy.domain.command.strategy;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.BurnPolicy;
import org.dxy.domain.model.vo.CleanPolicy;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.StrategyId;

import java.util.Set;

@Builder
public record UpdateOperationStrategyCommand(
        StrategyId strategyId,
        DeviceId deviceId,
        DiscModel discModel,
        Set<MagazineId> magazineIds,
        BurnPolicy burnPolicy,
        CleanPolicy cleanPolicy,
        MigrateReturnMode migrateReturnMode
) implements Command {
}
