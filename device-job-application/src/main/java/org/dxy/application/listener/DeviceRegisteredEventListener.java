package org.dxy.application.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.service.DeviceResourceSyncService;
import org.dxy.domain.command.task.CompleteDeviceConfigCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.dto.device.DeviceResourceSyncRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceRegisteredEventListener implements EventListener<DeviceRegisteredEvent> {

    private final DeviceResourceSyncService deviceResourceSyncService;
    private final TaskRepository taskRepository;
    @Lazy @Autowired private EventBus eventBus;

    @Override
    @Subscribe
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(DeviceRegisteredEvent event) {
        log.info("设备注册成功: {}, 开始同步资源", event.deviceName());

        deviceResourceSyncService.syncAndCollect(
                DeviceResourceSyncRequest.builder()
                        .deviceName(event.deviceName())
                        .host(event.host())
                        .port(event.port())
                        .build());

        TaskId taskId = event.taskId();
        if (taskId != null) {
            Task task = taskRepository.load(taskId);
            if (task != null) {
                try {
                    task.handle(CompleteDeviceConfigCommand.builder()
                            .taskId(event.taskId())
                            .build());
                    taskRepository.update(task);
                    List<DomainEvent> taskEvents = task.pullEvents();
                    taskEvents.forEach(eventBus::post);
                } catch (Exception e) {
                    log.error("完成设备配置任务失败: taskId={}", taskId.value(), e);
                }
            }
        }
    }
}
