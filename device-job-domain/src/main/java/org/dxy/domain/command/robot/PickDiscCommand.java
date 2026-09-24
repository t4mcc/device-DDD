package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：机械手抓盘
 */
@Builder
public record PickDiscCommand(
        TaskId taskId,
        RobotId robotId,
        DiscId discId
) implements Command {
}
