package org.dxy.domain.command.migrate;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MigrateId;

/**
 * 移盘命令（回迁流程）。
 */
@Builder
public record MoveDiscCommand(
        MigrateId migrateId,
        DiscId discId,
        DriveId driveId
) implements Command {
}
