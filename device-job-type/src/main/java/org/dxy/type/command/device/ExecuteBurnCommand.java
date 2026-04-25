package org.dxy.type.command.device;

import lombok.Builder;

@Builder
public record ExecuteBurnCommand(
        Long taskId,
        Long discId,
        Long driveId
) {
}
