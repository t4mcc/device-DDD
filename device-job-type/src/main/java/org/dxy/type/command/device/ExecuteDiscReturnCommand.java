package org.dxy.type.command.device;

import lombok.Builder;

@Builder
public record ExecuteDiscReturnCommand(
        Long taskId,
        Long discId,
        Long driveId
) {
}
