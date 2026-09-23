package org.dxy.domain.command.device;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;

@Builder
public record RegisterDeviceCommand(
        DeviceId deviceId,
        String ip,
        Integer port
) implements Command {
}
