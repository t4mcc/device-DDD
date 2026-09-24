package org.dxy.domain.command.drive;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：开始回迁
 */
@Builder
public record StartMigrateCommand(
        TaskId taskId,
        DriveId driveId
) implements Command {
}
