package org.dxy.domain.command.transport;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.Location;
import org.dxy.type.constant.JobType;

@Builder
public record CreateTransportJobCommand(
        Location source,
        Location target,
        JobType jobType,
        Long correlationId
) implements Command {
}
