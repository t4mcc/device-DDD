package org.dxy.domain.command.drive;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：光驱强制释放（失败兜底）
 */
@Builder
public record ForceReleaseDriveCommand(
        TaskId taskId,
        DriveId driveId
) implements Command {
}
