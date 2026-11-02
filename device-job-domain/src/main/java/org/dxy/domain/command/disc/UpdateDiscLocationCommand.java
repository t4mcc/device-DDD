package org.dxy.domain.command.disc;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.DiscStatus;

/**
 * 命令：登记光盘位置/状态
 */
@Builder
public record UpdateDiscLocationCommand(
        TaskId taskId,
        DiscId discId,
        DiscStatus newStatus,
        DiscPosition newLocation,
        DriveId currentDriveId
) implements Command {
}
