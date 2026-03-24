package org.dxy.domain.command.resource;

import lombok.Builder;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
public record DiscMoveCommand(
        TaskId taskId
) {
}
