package org.dxy.type.command.device;

import lombok.Builder;

@Builder
public record ExecuteAddDeviceCommand(
        String devIp,
        Integer devPort
) {
}
