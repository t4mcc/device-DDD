package org.dxy.domain.command.disc;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：登记光盘位置
 */
@Builder
public record UpdateDiscLocationCommand(
        TaskId taskId,
        DiscId discId,
        DiscPosition newLocation,
        DriveId currentDriveId
) implements Command {
}
