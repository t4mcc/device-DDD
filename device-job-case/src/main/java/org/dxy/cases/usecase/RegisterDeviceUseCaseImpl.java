package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.RegisterDeviceUseCase;
import org.dxy.domain.command.device.RegisterDeviceCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.port.repository.DeviceRepository;
import org.springframework.stereotype.Component;

/**
 * 用例实现：注册设备
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RegisterDeviceUseCaseImpl implements RegisterDeviceUseCase {

    private final DeviceRepository deviceRepository;
    private final EventBus eventBus;

    @Override
    public void execute(RegisterDeviceCommand command) {
        Device device = Device.register(command.deviceId(), command.ip(), command.port());
        deviceRepository.save(device);
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[RegisterDevice] device registered | deviceId={}", command.deviceId().value());
    }
}
