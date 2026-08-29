package org.dxy.domain.command.burn;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.BurnId;

@Builder
public record MoveDiscCommand(
        BurnId burnId,
        DiscId discId,
        DriveId driveId
) implements Command {
}
