package org.dxy.application.service;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.TaskCreatedCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.device.AddDeviceRequest;
import org.dxy.type.dto.device.AddDeviceResult;
import org.dxy.type.dto.device.CreateTaskRequest;
import org.dxy.type.dto.device.CreateTaskResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceTaskApplicationService {

    private final TaskRepository taskRepository;
    private final EventBus eventBus;
    private final IdGenerator idGenerator;

    @Transactional
    public AddDeviceResult addDevice(AddDeviceRequest request) {
        validate(request);

        TaskId taskId = TaskId.of(idGenerator.generateId());
        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(taskId)
                .taskType(TaskType.DEVICE_CONFIG)
                .build());

        try {
            DeviceId deviceId = DeviceId.of(idGenerator.generateId());
            Device device = Device.register(deviceId, request.getDeviceName(), request.getHost(), request.getPort());

            task.completeDeviceConfig(deviceId);
            taskRepository.save(task);
            publish(task.pullEvents());
            publish(device.pullEvents());

            return AddDeviceResult.builder()
                    .taskId(taskId.value())
                    .deviceId(deviceId.value())
                    .deviceCode(request.getDeviceName())
                    .deviceName(request.getDeviceName())
                    .build();
        } catch (RuntimeException e) {
            task.failDeviceConfig("DEVICE_CONFIG_FAILED", e.getMessage());
            taskRepository.save(task);
            publish(task.pullEvents());
            throw e;
        }
    }

    @Transactional
    public CreateTaskResult createTask(CreateTaskRequest request) {
        TaskType taskType = TaskType.valueOf(request.getTaskType().toUpperCase());
        TaskId taskId = TaskId.of(idGenerator.generateId());
        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(taskId)
                .taskType(taskType)
                .build());

        taskRepository.save(task);
        List<DomainEvent> events = task.pullEvents();
        // 5. 创建事件副本用于发布
        List<DomainEvent> eventsCopy = new ArrayList<>(events);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                // 使用事务提交前保存的事件副本
                eventsCopy.forEach(eventBus::post);
            }
        });

        log.info("创建任务: taskId={}, type={}, status={}", taskId.value(), taskType, task.getStatus());
        return CreateTaskResult.builder()
                .taskId(taskId.value())
                .taskType(taskType.name())
                .status(task.getStatus().name())
                .build();
    }

    private void publish(List<DomainEvent> events) {
        events.forEach(eventBus::post);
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
