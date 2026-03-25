package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description: 移盘命令
 * @ author: dxy
 * @ createTime: 2026/3/16 22:58
 */
@Builder
public record MoveDiscCommand(
        TaskId taskId
) implements Command {
}