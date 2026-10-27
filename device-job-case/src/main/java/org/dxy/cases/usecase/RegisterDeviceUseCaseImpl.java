package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.RegisterDeviceUseCase;
import org.dxy.domain.command.device.RegisterDeviceCommand;
import org.dxy.domain.model.vo.id.DeviceId;
import org.springframework.stereotype.Component;

/**
 * 注册/重新注册设备：复用 {@link CreateDeviceUseCaseImpl} 的建档编排，使用已有设备 ID。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RegisterDeviceUseCaseImpl implements RegisterDeviceUseCase {

    private final CreateDeviceUseCaseImpl createDeviceUseCase;

    @Override
    public void execute(RegisterDeviceCommand command) {
        DeviceId id = createDeviceUseCase.provision(command, false);
        log.info("[注册设备] 完成 | deviceId={}", id.value());
    }
}
