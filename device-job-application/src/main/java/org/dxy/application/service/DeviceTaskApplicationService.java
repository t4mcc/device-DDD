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
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.SlotId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.device.AddDeviceRequest;
import org.dxy.type.dto.device.AddDeviceResult;
import org.dxy.type.dto.device.DeviceResourceSyncRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceTaskApplicationService {

    private final TaskRepository taskRepository;
    private final EventBus eventBus;
    private final IdGenerator idGenerator;
    private final DeviceResourceSyncService deviceResourceSyncService;

    @Transactional
    public AddDeviceResult addDevice(AddDeviceRequest request) {
        validate(request);

        TaskId taskId = TaskId.of(request.getTaskId() == null ? idGenerator.generateId() : request.getTaskId());
        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(taskId)
                .taskType(TaskType.DEVICE_CONFIG)
                .build());

        try {
            DeviceResourceSyncService.SyncContext syncContext = deviceResourceSyncService.syncAndCollect(DeviceResourceSyncRequest.builder()
                    .deviceCode(request.getDeviceName())
                    .deviceName(request.getDeviceName())
                    .host(request.getHost())
                    .port(request.getPort())
                    .build());

            Device device = Device.register(
                    DeviceId.of(syncContext.getDeviceId()),
                    request.getDeviceName(),
                    request.getHost(),
                    request.getPort(),
                    syncContext.getRobotIds().stream().map(RobotId::of).toList(),
                    syncContext.getDriveIds().stream().map(DriveId::of).toList(),
                    syncContext.getSlotIds().stream().map(SlotId::of).toList()
            );

            task.completeDeviceConfig(DeviceId.of(syncContext.getDeviceId()));
            taskRepository.save(task);
            publish(task.pullEvents());
            publish(device.pullEvents());

            return AddDeviceResult.builder()
                    .taskId(taskId.value())
                    .deviceId(syncContext.getDeviceId())
                    .deviceCode(syncContext.getDeviceCode())
                    .deviceName(request.getDeviceName())
                    .robotIds(syncContext.getRobotIds())
                    .driveIds(syncContext.getDriveIds())
                    .magazineIds(syncContext.getMagazineIds())
                    .slotIds(syncContext.getSlotIds())
                    .syncResult(syncContext.toResult())
                    .build();
        } catch (RuntimeException e) {
            task.failDeviceConfig("DEVICE_CONFIG_FAILED", e.getMessage());
            taskRepository.save(task);
            publish(task.pullEvents());
            throw e;
        }
    }

    private void publish(List<DomainEvent> events) {
        events.forEach(eventBus::post);
    }

    private void validate(AddDeviceRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Add device request must not be null");
        }
        if (request.getDeviceName() == null || request.getDeviceName().isBlank()) {
            throw new IllegalArgumentException("Device name must not be blank");
        }
        if (request.getHost() == null || request.getHost().isBlank()) {
            throw new IllegalArgumentException("Device host must not be blank");
        }
        if (request.getPort() == null || request.getPort() <= 0) {
            throw new IllegalArgumentException("Device port must be positive");
        }
    }
}
