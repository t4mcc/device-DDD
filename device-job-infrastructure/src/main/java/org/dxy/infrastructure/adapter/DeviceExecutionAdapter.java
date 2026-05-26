package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.DeviceExecution;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.DriveControl;
import org.dxy.domain.port.RobotArmControl;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceExecutionAdapter implements DeviceExecution {

    private final RobotArmControl robotArmControl;
    private final DriveControl driveControl;

    @Override
    public void moveDisc(TaskId taskId, DiscId discId, DriveId driveId) {
        log.info("移盘: taskId={}, discId={}, driveId={}", taskId, discId, driveId);
        DeviceResult result = robotArmControl.placeDiscToDrive(discId, driveId);
        if (result != null && !result.isSuccess()) {
            log.error("移盘失败: taskId={}, errorCode={}, reason={}",
                    taskId, result.getErrorCode(), result.getMessage());
            throw new RuntimeException("移盘失败: " + result.getMessage());
        }
    }

    @Override
    public void burn(TaskId taskId, DiscId discId, DriveId driveId) {
        log.info("刻录: taskId={}, discId={}, driveId={}", taskId, discId, driveId);
        DeviceResult result = driveControl.startBurn(driveId);
        if (result != null && !result.isSuccess()) {
            log.error("刻录失败: taskId={}, errorCode={}, reason={}",
                    taskId, result.getErrorCode(), result.getMessage());
            throw new RuntimeException("刻录失败: " + result.getMessage());
        }
    }

    @Override
    public void returnDisc(TaskId taskId, DiscId discId, DriveId driveId) {
        log.info("还盘: taskId={}, discId={}, driveId={}", taskId, discId, driveId);
        DeviceResult result = robotArmControl.returnDisc(discId, driveId);
        if (result != null && !result.isSuccess()) {
            log.error("还盘失败: taskId={}, errorCode={}, reason={}",
                    taskId, result.getErrorCode(), result.getMessage());
            throw new RuntimeException("还盘失败: " + result.getMessage());
        }
    }
}
