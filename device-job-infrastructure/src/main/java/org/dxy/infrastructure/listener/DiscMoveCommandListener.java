package org.dxy.infrastructure.listener;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.DiscMoveCommand;
import org.dxy.domain.event.burn.DiscMoveFailedEvent;
import org.dxy.domain.event.burn.DiscMoveSucceededEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.RobotArmControl;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/4/7 21:49
 */

@Slf4j
@Component
@RequiredArgsConstructor
public class DiscMoveCommandListener {
    private final EventBus eventBus;
    private final RobotArmControl robotArmControl;


    public void on(DiscMoveCommand command){
        TaskId taskId = command.taskId();
        DiscId discId = command.discId();
        DriveId driveId = command.driveId();

        try {
            // 1️⃣ 调用设备
            DeviceResult result = robotArmControl.placeDiscToDrive(discId, driveId);

            // 2️⃣ 根据结果发布事件
            if (result.isSuccess()) {
                eventBus.post(
                        DiscMoveSucceededEvent.builder()
                                .taskId(taskId)
                                .discId(discId)
                                .driveId(driveId)
                                .build()
                );
            } else {
                // 构建失败事件
                eventBus.post(
                        DiscMoveFailedEvent.builder()
                                .taskId(taskId)
                                .discId(discId)
                                .driveId(driveId)
                                .reason(result.getMessage() != null ? result.getMessage() : "Unknown error")
                                .errorCode(result.getErrorCode())
                                .build()
                );
            }
        } catch (Exception e) {
            // 3️⃣ 捕获异常，发布失败事件，并可进入重试或死信队列
            eventBus.post(
                    DiscMoveFailedEvent.builder()
                            .taskId(taskId)
                            .discId(discId)
                            .driveId(driveId)
                            .reason(e.getMessage() != null ? e.getMessage() : "Exception during device operation")
                            .errorCode("DEVICE_EXCEPTION")
                            .build()
            );

            // TODO: 可以把 taskId/discId 放入重试队列或死信队列
            log.error("Disc move failed for discId={} driveId={}, taskId={}", discId, driveId, taskId, e);
        }
    }

}
