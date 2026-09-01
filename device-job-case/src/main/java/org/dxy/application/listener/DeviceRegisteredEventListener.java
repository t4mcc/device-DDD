package org.dxy.application.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.out.TaskRecordPort;
import org.dxy.application.usecase.SyncDeviceResourceUseCaseImpl;
import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.dto.device.DeviceResourceSyncRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceRegisteredEventListener implements EventListener<DeviceRegisteredEvent> {

    private final SyncDeviceResourceUseCaseImpl syncDeviceResourceUseCase;
    private final TaskRecordPort taskRecordPort;

    @Override
    @Subscribe
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(DeviceRegisteredEvent event) {
        log.info("设备注册成功: {}, 开始同步资源", event.deviceName());

        syncDeviceResourceUseCase.syncAndCollect(
                DeviceResourceSyncRequest.builder()
                        .deviceName(event.deviceName())
                        .host(event.host())
                        .port(event.port())
                        .build());

        TaskId taskId = event.taskId();
        if (taskId != null) {
            taskRecordPort.updateStatus(taskId, "SUCCESS");
            log.info("设备配置任务完成: taskId={}", taskId.value());
        }
    }
}
