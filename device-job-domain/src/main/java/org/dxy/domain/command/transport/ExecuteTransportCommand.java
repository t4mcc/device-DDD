package org.dxy.domain.command.transport;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.JobId;
import org.dxy.type.constant.JobType;

@Builder
public record ExecuteTransportCommand(
        JobId jobId,
        JobType jobType,
        DiscId discId,
        Location source,
        Location target
) implements Command {
}
