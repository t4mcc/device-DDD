package org.dxy.infrastructure.adapter;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.DeviceExecution;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.infrastructure.device.DeviceOperator;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.DeviceResult;
import org.dxy.type.event.device.BurnCompleted;
import org.dxy.type.event.device.DiscMoveCompleted;
import org.dxy.type.event.device.DiscReturnCompleted;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class DeviceExecutionAdapter implements DeviceExecution {

    private final DeviceOperator deviceOperator;
    private final EventBus eventBus;

    public DeviceExecutionAdapter(DeviceOperator deviceOperator, @Lazy EventBus eventBus) {
        this.deviceOperator = deviceOperator;
        this.eventBus = eventBus;
    }

    @Override
    public void moveDisc(TaskId taskId, TaskType taskType, DiscId discId, DriveId driveId) {
        log.info("移盘: taskId={}, discId={}, driveId={}", taskId, discId, driveId);
        DeviceResult result = deviceOperator.placeDisc(discId, driveId);
        eventBus.post(new DiscMoveCompleted(
                taskId.value(), taskType.name(), discId.value(), driveId.value(),
                result.isSuccess(), result.getErrorCode(), result.getMessage()));
    }

    @Override
    public void burn(TaskId taskId, TaskType taskType, DiscId discId, DriveId driveId) {
        log.info("刻录: taskId={}, discId={}, driveId={}", taskId, discId, driveId);
        DeviceResult result = deviceOperator.startBurn(driveId);
        eventBus.post(new BurnCompleted(
                taskId.value(), taskType.name(), discId.value(), driveId.value(),
                result.isSuccess(), result.getErrorCode(), result.getMessage()));
    }

    @Override
    public void returnDisc(TaskId taskId, TaskType taskType, DiscId discId, DriveId driveId) {
        log.info("还盘: taskId={}, discId={}, driveId={}", taskId, discId, driveId);
        DeviceResult result = deviceOperator.returnDisc(discId, driveId);
        eventBus.post(new DiscReturnCompleted(
                taskId.value(), taskType.name(), discId.value(), driveId.value(),
                result.isSuccess(), result.getErrorCode(), result.getMessage()));
    }
}
