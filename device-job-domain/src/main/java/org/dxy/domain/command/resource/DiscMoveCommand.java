package org.dxy.domain.command.resource;

import lombok.Builder;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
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
