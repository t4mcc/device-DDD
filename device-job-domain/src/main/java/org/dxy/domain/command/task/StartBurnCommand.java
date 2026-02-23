package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.model.vo.TaskId;

@Builder
public record StartBurnCommand(
        TaskId taskId
) {
}
