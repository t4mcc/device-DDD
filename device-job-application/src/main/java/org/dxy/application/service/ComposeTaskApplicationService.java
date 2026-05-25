package org.dxy.application.service;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.TaskCreatedCommand;
import org.dxy.domain.command.compose.CreateDeviceCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 综合任务应用服务（使用统一 Task 聚合）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ComposeTaskApplicationService {

    private final TaskRepository taskRepository;
    private final EventBus eventBus;

    @Transactional
    public void handle(CreateDeviceCommand command) {
        log.info("创建综合任务，任务ID: {}, 设备ID: {}, 光驱数量: {}, 光盘数量: {}",
            command.taskId(), command.deviceId(),
            command.driveIds() != null ? command.driveIds().size() : 0,
            command.discIds() != null ? command.discIds().size() : 0);

        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(command.taskId())
                .taskType(command.taskType())
                .build());

        task.addDevice(command.deviceId(), command.driveIds(), command.discIds());

        taskRepository.save(task);

        List<DomainEvent> events = task.pullEvents();
        events.forEach(eventBus::post);

        log.info("综合任务创建完成，任务ID: {}", command.taskId());
    }
}
