package org.dxy.cases.port.in.command;

import org.dxy.domain.command.device.RegisterDeviceCommand;

/**
 * 用例接口：注册设备
 */
public interface RegisterDeviceUseCase {
    void execute(RegisterDeviceCommand command);
}
