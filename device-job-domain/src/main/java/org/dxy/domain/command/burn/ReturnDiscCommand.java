package org.dxy.domain.command.burn;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
public record ReturnDiscCommand(
        BurnId burnId,
        DiscId discId,
        DriveId driveId
) implements Command {
}
