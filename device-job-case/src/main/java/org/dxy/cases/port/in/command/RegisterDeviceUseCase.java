package org.dxy.cases.port.in.command;

import org.dxy.domain.command.device.RegisterDeviceCommand;

public interface RegisterDeviceUseCase {
    void execute(RegisterDeviceCommand command);
}
