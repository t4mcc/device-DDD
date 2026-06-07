package org.dxy.infrastructure.adapter;

import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.DeviceExecution;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.infrastructure.device.DeviceOperator;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class DeviceExecutionAdapter implements DeviceExecution {

    private final DeviceOperator deviceOperator;

    public DeviceExecutionAdapter(DeviceOperator deviceOperator) {
        this.deviceOperator = deviceOperator;
    }

    @Override
    public DeviceResult moveDisc(TaskId taskId, TaskType taskType, DiscId discId, DriveId driveId) {
        log.info("移盘: taskId={}, discId={}, driveId={}", taskId, discId, driveId);
        return deviceOperator.placeDisc(discId, driveId);
    }

    @Override
    public DeviceResult burn(TaskId taskId, TaskType taskType, DiscId discId, DriveId driveId) {
        log.info("刻录: taskId={}, discId={}, driveId={}", taskId, discId, driveId);
        return deviceOperator.startBurn(driveId);
    }

    @Override
    public DeviceResult returnDisc(TaskId taskId, TaskType taskType, DiscId discId, DriveId driveId) {
        log.info("还盘: taskId={}, discId={}, driveId={}", taskId, discId, driveId);
        return deviceOperator.returnDisc(discId, driveId);
    }
}
