package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：创建扫描任务
 */
@Builder
public record CreateScanTaskCommand(
        TaskId taskId,
        String businessSource,
        DriveId targetDriveId
) implements Command {
}
