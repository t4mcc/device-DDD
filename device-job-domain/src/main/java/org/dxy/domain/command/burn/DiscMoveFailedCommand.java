package org.dxy.domain.command.burn;

import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import lombok.Builder;

@Builder
public record DiscMoveFailedCommand(TaskId taskId,
                                    DiscId discId,
                                    DriveId driveId,
                                     String errorCode,
                                    String errorReason
) implements Command {
}