package org.dxy.cases.saga;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.domain.event.exec.MigrationCompletedEvent;
import org.dxy.domain.event.exec.MigrationFailedEvent;
import org.dxy.domain.event.exec.MigrationStartedEvent;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 应用层：回迁任务事件驱动编排
 */
@Component
public class MigrateSaga extends AbstractTransferSaga {

    public MigrateSaga(DeviceRepository deviceRepository,
                       RobotArmRepository robotArmRepository,
                       MagazineRepository magazineRepository,
                       DriveRepository driveRepository,
                       DiscRepository discRepository,
                       TaskRepository taskRepository,
                       DeviceExecution deviceExecution,
                       EventBus eventBus,
                       StateSyncPolicy stateSyncPolicy,
                       CompensationPolicy compensationPolicy,
                       SagaStateStore stateStore) {
        super(deviceRepository, robotArmRepository, magazineRepository, driveRepository,
                discRepository, taskRepository, deviceExecution, eventBus, stateSyncPolicy, compensationPolicy, stateStore);
    }

    @Override
    protected TaskType supportedType() {
        return TaskType.MIGRATE;
    }

    @Override
    protected void executeOnDrive(SagaState s) {
        DeviceResult result = deviceExecution.startMigrate(s.getDriveId());
        eventBus.post(MigrationStartedEvent.builder()
                .deviceId(s.getDeviceId().value()).taskId(s.getTaskId())
                .discId(s.getDiscId()).driveId(s.getDriveId()).build());
        if (result.isSuccess()) {
            eventBus.post(MigrationCompletedEvent.builder()
                    .deviceId(s.getDeviceId().value()).taskId(s.getTaskId())
                    .discId(s.getDiscId()).driveId(s.getDriveId()).result("SUCCESS").build());
        } else {
            eventBus.post(MigrationFailedEvent.builder()
                    .deviceId(s.getDeviceId().value()).taskId(s.getTaskId())
                    .discId(s.getDiscId()).driveId(s.getDriveId()).errorCode(result.getErrorCode()).reason(result.getMessage()).build());
        }
    }
}
