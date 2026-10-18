package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.SetDeviceActivatedUseCase;
import org.dxy.domain.command.device.SetDeviceActivatedCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.springframework.stereotype.Component;

/**
 * 设置设备激活状态（激活/停用）。
 * <p>纯领域状态变更：不改硬件，改聚合后发布 DeviceActivated/DeviceDeactivated。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SetDeviceActivatedUseCaseImpl implements SetDeviceActivatedUseCase {

    private static final DeviceId DEMO_DEVICE = DeviceId.builder().value(1L).build();

    private final DeviceRepository deviceRepository;
    private final EventBus eventBus;

    @Override
    public void execute(SetDeviceActivatedCommand command) {
        DeviceId deviceId = command.deviceId() != null ? command.deviceId() : DEMO_DEVICE;
        Device device = deviceRepository.load(deviceId);
        if (device == null) {
            throw new IllegalStateException("设备不存在: " + deviceId.value());
        }
        if (command.activated()) {
            device.activate();
        } else {
            device.deactivate();
        }
        deviceRepository.save(device);
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[设备激活状态变更] deviceId={}, activated={}", deviceId.value(), command.activated());
    }
}
