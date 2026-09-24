package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：显式指定光盘与光驱
 */
@Builder
public record AssignDiscAndDriveCommand(
        TaskId taskId,
        DiscId discId,
        DriveId driveId
) implements Command {
}
