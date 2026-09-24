package org.dxy.domain.command.drive;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：光驱故障登记（外部 Failed 事实）
 */
@Builder
public record MarkDriveFaultCommand(
        DriveId driveId,
        TaskId taskId,
        String reason
) implements Command {
}
