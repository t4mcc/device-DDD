package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：启动还盘流程
 */
@Builder
public record ReturnDiscCommand(
        TaskId taskId,
        DiscId discId
) implements Command {
}
