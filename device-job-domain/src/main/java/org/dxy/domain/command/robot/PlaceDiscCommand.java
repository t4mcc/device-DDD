package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.LocationType;

/**
 * 命令：机械手放盘
 */
@Builder
public record PlaceDiscCommand(
        TaskId taskId,
        DiscId discId,
        LocationType targetType,
        Long targetRef
) implements Command {
}
