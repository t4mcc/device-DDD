package org.dxy.domain.command.drive;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：光驱忙碌登记（外部 Started 事实）
 */
@Builder
public record MarkDriveBusyCommand(
        DriveId driveId,
        TaskId taskId
) implements Command {
}
