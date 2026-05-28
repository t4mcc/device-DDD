package org.dxy.domain.command.burn;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
public record DiscReturnFailedCommand(TaskId taskId,
                                      DiscId discId,
                                      DriveId driveId,
                                      String errorCode,
                                      String errorReason
) implements Command {
}