package org.dxy.domain.command.migrate;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MigrateId;

/**
 * 回迁命令（数据读取）。
 */
@Builder
public record FetchDiscCommand(
        MigrateId migrateId,
        DiscId discId,
        DriveId driveId
) implements Command {
}
