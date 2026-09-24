package org.dxy.domain.command.drive;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：光驱装载登记
 */
@Builder
public record LoadDriveCommand(
        TaskId taskId,
        DriveId driveId,
        DiscId discId
) implements Command {
}
