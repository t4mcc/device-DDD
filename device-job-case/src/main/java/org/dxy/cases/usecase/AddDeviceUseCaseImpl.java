package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.AddDeviceUseCase;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.type.dto.device.AddDeviceRequest;
import org.dxy.type.dto.device.AddDeviceResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AddDeviceUseCaseImpl implements AddDeviceUseCase {

    private final IdGenerator idGenerator;
    private final DeviceRepository deviceRepository;
    private final EventBus eventBus;

    @Transactional
    @Override
    public AddDeviceResult execute(AddDeviceRequest request) {
        validate(request);

        DeviceId deviceId = DeviceId.builder().value(idGenerator.generateId()).build();
        Device device = Device.register(deviceId, request.getDeviceName(), request.getHost(), request.getPort());

        deviceRepository.save(device);

        List<DomainEvent> events = device.pullEvents();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                events.forEach(eventBus::post);
            }
        });

        log.info("[Device] device registered | deviceId={}, name={}", deviceId.value(), request.getDeviceName());
        return AddDeviceResult.builder()
                .deviceId(deviceId.value())
                .deviceCode(request.getDeviceName())
                .deviceName(request.getDeviceName())
                .build();
    }

    private void validate(AddDeviceRequest request) {
        if (request == null) throw new IllegalArgumentException("Add device request must not be null");
        if (request.getDeviceName() == null || request.getDeviceName().isBlank())
            throw new IllegalArgumentException("Device name must not be blank");
        if (request.getHost() == null || request.getHost().isBlank())
            throw new IllegalArgumentException("Device host must not be blank");
        if (request.getPort() == null || request.getPort() <= 0)
            throw new IllegalArgumentException("Device port must be positive");
    }
}
