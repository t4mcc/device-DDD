package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description: 还盘命令
 * @ author: dxy
 * @ createTime: 2026/3/16 23:02
 */
@Builder
public record ReturnDiscCommand(
        TaskId taskId,      // 任务ID
        DiscId discId,      // 光盘ID
        DriveId driveId     // 驱动器ID
) implements Command {
}