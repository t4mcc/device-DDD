package org.dxy.domain.command.move;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MoveId;

/**
 * 移盘命令（移动操作）。
 */
@Builder
public record MoveDiscCommand(
        MoveId moveId,
        DiscId discId,
        DriveId driveId
) implements Command {
}
