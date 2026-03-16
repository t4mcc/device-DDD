package org.dxy.domain.command.task;

import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description: 创建刻录任务命令
 * @ author: dxy
 * @ createTime: 2026/3/16 22:56
 */
public record CreateBurnTaskCommand(
        TaskId taskId,
        DiscId discId,
        DriveId driveId
) {
}