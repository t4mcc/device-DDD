package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CreateDeviceUseCase;
import org.dxy.domain.command.device.RegisterDeviceCommand;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DeviceProvisionPort;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.springframework.stereotype.Component;

/**
 * 添加设备：新 ID 才允许建档，避免覆盖已有设备资源。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateDeviceUseCaseImpl implements CreateDeviceUseCase {

    private final DeviceExecution deviceExecution;
    private final DeviceProvisionPort deviceProvisionPort;
    private final DeviceRepository deviceRepository;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;

    @Override
    public DeviceId execute(RegisterDeviceCommand command) {
        long deviceId = command.deviceId() != null
                ? command.deviceId().value() : idGenerator.generateId();
        DeviceId id = DeviceId.builder().value(deviceId).build();
        if (deviceRepository.load(id) != null) {
            throw new IllegalStateException("设备已存在: " + deviceId);
        }

        String modelCode = deviceExecution.readDeviceModel(command.ip(), command.port());
        DeviceModel model = DeviceModel.fromCode(modelCode);
        Device device = deviceProvisionPort.provision(deviceId, command.ip(), command.port(), model);
        device.pullEvents().forEach(eventBus::post);
        log.info("[添加设备] 完成 | deviceId={}, model={}", deviceId, model.getCode());
        return id;
    }
}
