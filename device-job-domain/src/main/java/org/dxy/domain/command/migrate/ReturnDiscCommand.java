package org.dxy.domain.command.migrate;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MigrateId;

/**
 * 还盘命令（回迁流程）。
 */
@Builder
public record ReturnDiscCommand(
        MigrateId migrateId,
        DiscId discId,
        DriveId driveId
) implements Command {
}
