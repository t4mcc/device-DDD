package org.dxy.application.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.in.command.AddDeviceUseCase;
import org.dxy.application.port.out.TaskRecordPort;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.type.constant.TaskType;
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
    private final TaskRecordPort taskRecordPort;
    private final EventBus eventBus;

    @Transactional
    @Override
    public AddDeviceResult execute(AddDeviceRequest request) {
        validate(request);

        TaskId taskId = TaskId.of(idGenerator.generateId());
        DeviceId deviceId = DeviceId.of(idGenerator.generateId());
        Device device = Device.register(taskId, deviceId, request.getDeviceName(), request.getHost(), request.getPort());

        deviceRepository.save(device);
        taskRecordPort.saveTaskRecord(taskId, TaskType.DEVICE_CONFIG, "INIT");

        List<DomainEvent> events = device.pullEvents();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                events.forEach(eventBus::post);
            }
        });

        return AddDeviceResult.builder()
                .taskId(taskId.value())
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
