package org.dxy.domain.command.burn;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ProcessId;

@Builder
public record ReturnDiscCommand(
        ProcessId processId,
        DiscId discId,
        DriveId driveId
) implements Command {
}
