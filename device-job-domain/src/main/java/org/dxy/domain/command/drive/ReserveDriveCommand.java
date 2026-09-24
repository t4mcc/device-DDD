package org.dxy.domain.command.drive;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：预留光驱
 */
@Builder
public record ReserveDriveCommand(
        TaskId taskId,
        DriveId driveId
) implements Command {
}
