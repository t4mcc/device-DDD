package org.dxy.application.port.in.command;

import org.dxy.type.dto.device.AddDeviceRequest;
import org.dxy.type.dto.device.AddDeviceResult;

public interface AddDeviceUseCase {

    AddDeviceResult execute(AddDeviceRequest request);
}
