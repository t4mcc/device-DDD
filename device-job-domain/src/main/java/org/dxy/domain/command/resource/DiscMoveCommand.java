package org.dxy.domain.command.resource;

import org.dxy.domain.model.vo.DiscId;
import org.dxy.domain.model.vo.DriveId;

public record DiscMoveCommand(
        DiscId discId,
        DriveId driveId
) {
    public boolean isDiscSpecified() {
        return discId != null;
    }

    public boolean isDriveSpecified() {
        return driveId != null;
    }
}
