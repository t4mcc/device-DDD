package org.dxy.domain.command.transport;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.JobId;

@Builder
public record MoveToDriveCommand(
        JobId jobId,
        String jobType,
        DiscId discId,
        Location source,
        DriveId driveId
) implements Command {
}
