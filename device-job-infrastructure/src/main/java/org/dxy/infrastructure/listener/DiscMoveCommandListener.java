package org.dxy.infrastructure.listener;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.burn.DiscMoveFailedEvent;
import org.dxy.domain.event.burn.DiscMoveSucceededEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.RobotArmControl;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiscMoveCommandListener {
    private final EventBus eventBus;
    private final RobotArmControl robotArmControl;

    public void on(DiscMoveCommand command) {
        TaskId taskId = command.taskId();
        DiscId discId = command.discId();
        DriveId driveId = command.driveId();

        try {
            DeviceResult result = robotArmControl.placeDiscToDrive(discId, driveId);
            if (result.isSuccess()) {
                eventBus.post(DiscMoveSucceededEvent.builder()
                        .taskId(taskId)
                        .discId(discId)
                        .driveId(driveId)
                        .build());
            } else {
                eventBus.post(DiscMoveFailedEvent.builder()
                        .taskId(taskId)
                        .discId(discId)
                        .driveId(driveId)
                        .errorReason(result.getMessage() != null ? result.getMessage() : "Unknown error")
                        .errorCode(result.getErrorCode())
                        .build());
            }
        } catch (Exception e) {
            eventBus.post(DiscMoveFailedEvent.builder()
                    .taskId(taskId)
                    .discId(discId)
                    .driveId(driveId)
                    .errorReason(e.getMessage() != null ? e.getMessage() : "Exception during device operation")
                    .errorCode("DEVICE_EXCEPTION")
                    .build());
            log.error("Disc move failed for discId={} driveId={}, taskId={}", discId, driveId, taskId, e);
        }
    }
}
