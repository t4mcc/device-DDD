package org.dxy.type.command.device;
import lombok.Builder;

@Builder
public record ExecuteDiscMoveCommand(
        Long taskId,
        Long discId,
        Long driveId
) {
}
