package org.dxy.cases.saga;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.event.exec.BurnFailedEvent;
import org.dxy.domain.event.exec.BurnStartedEvent;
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
 * 应用层：刻录任务事件驱动编排（预备→取盘装载→执行→归还→闭环）
 */
@Component
public class BurnSaga extends AbstractTransferSaga {

    public BurnSaga(DeviceRepository deviceRepository,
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
        return TaskType.BURN;
    }

    @Override
    protected void executeOnDrive(SagaState s) {
        DeviceResult result = deviceExecution.startBurn(s.getDriveId());
        eventBus.post(BurnStartedEvent.builder()
                .deviceId(s.getDeviceId().value()).taskId(s.getTaskId())
                .discId(s.getDiscId()).driveId(s.getDriveId()).build());
        if (result.isSuccess()) {
            eventBus.post(BurnCompletedEvent.builder()
                    .deviceId(s.getDeviceId().value()).taskId(s.getTaskId())
                    .discId(s.getDiscId()).driveId(s.getDriveId()).result("SUCCESS").build());
        } else {
            eventBus.post(BurnFailedEvent.builder()
                    .deviceId(s.getDeviceId().value()).taskId(s.getTaskId())
                    .discId(s.getDiscId()).driveId(s.getDriveId()).errorCode(result.getErrorCode()).reason(result.getMessage()).build());
        }
    }
}
