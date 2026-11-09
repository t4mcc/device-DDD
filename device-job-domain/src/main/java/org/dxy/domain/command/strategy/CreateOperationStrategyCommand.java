package org.dxy.domain.command.strategy;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.BurnMode;
import org.dxy.domain.model.vo.CleanMode;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;

import java.util.Set;

@Builder
public record CreateOperationStrategyCommand(
        DeviceId deviceId,
        DiscModel discModel,
        Set<MagazineId> magazineIds,
        BurnMode burnMode,
        String burnCron,
        CleanMode cleanMode,
        String cleanCron,
        MigrateReturnMode migrateReturnMode
) implements Command {
}
