package org.dxy.application.saga.command;

import lombok.Builder;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
public record StartBurnCommand(
        Long sagaId,
        DiscId discId,
        DriveId driveId
) {
}
