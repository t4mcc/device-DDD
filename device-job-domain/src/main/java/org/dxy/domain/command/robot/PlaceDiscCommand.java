package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.LocationType;

@Builder
public record PlaceDiscCommand(
        TaskId taskId,
        RobotId robotId,
        DiscId discId,
        LocationType targetType,
        Long targetRef
) implements Command {
}
