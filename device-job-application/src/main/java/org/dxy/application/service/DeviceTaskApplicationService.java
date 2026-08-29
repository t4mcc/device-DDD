package org.dxy.application.service;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.TaskRecordPort;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.device.AddDeviceRequest;
import org.dxy.type.dto.device.AddDeviceResult;
import org.dxy.type.dto.device.CreateTaskRequest;
import org.dxy.type.dto.device.CreateTaskResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceTaskApplicationService {

    private final IdGenerator idGenerator;
    private final DeviceRepository deviceRepository;
    private final TaskRecordPort taskRecordPort;
    private final BurnApplicationService burnApplicationService;
    private final EventBus eventBus;

    /**
     * 添加设备：注册设备聚合 + 写入任务 UI 展示数据。
     */
    @Transactional
    public AddDeviceResult addDevice(AddDeviceRequest request) {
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

    /**
     * 创建任务：写入任务 UI 展示数据，然后启动刻录领域流程。
     *
     * <p>任务本身只是对外展示的 UI 数据；刻录领域由
     * {@link BurnApplicationService#startBurn()} 独立启动。</p>
     */
    @Transactional
    public CreateTaskResult createTask(CreateTaskRequest request) {
        TaskType taskType = TaskType.valueOf(request.getTaskType().toUpperCase());
        TaskId taskId = TaskId.of(idGenerator.generateId());

        taskRecordPort.saveTaskRecord(taskId, taskType, "NEW");

        if (taskType == TaskType.BURN || taskType == TaskType.MIGRATE || taskType == TaskType.CLEANUP) {
            log.info("启动烧录流程: taskId={}, type={}", taskId.value(), taskType);
            burnApplicationService.startBurn();
        }

        log.info("创建任务: taskId={}, type={}", taskId.value(), taskType);
        return CreateTaskResult.builder()
                .taskId(taskId.value())
                .taskType(taskType.name())
                .status("NEW")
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
