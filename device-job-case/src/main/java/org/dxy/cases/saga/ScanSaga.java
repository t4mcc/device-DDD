package org.dxy.cases.saga;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.domain.event.exec.ScanCompletedEvent;
import org.dxy.domain.event.exec.ScanFailedEvent;
import org.dxy.domain.event.exec.ScanStartedEvent;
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
 * 应用层：扫描任务事件驱动编排
 */
@Component
public class ScanSaga extends AbstractTransferSaga {

    public ScanSaga(DeviceRepository deviceRepository,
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
        return TaskType.SCAN;
    }

    @Override
    protected void executeOnDrive(SagaState s) {
        DeviceResult result = deviceExecution.startScan(s.getDriveId());
        eventBus.post(ScanStartedEvent.builder()
                .deviceId(s.getDeviceId().value()).taskId(s.getTaskId())
                .discId(s.getDiscId()).driveId(s.getDriveId()).build());
        if (result.isSuccess()) {
            eventBus.post(ScanCompletedEvent.builder()
                    .deviceId(s.getDeviceId().value()).taskId(s.getTaskId())
                    .discId(s.getDiscId()).driveId(s.getDriveId()).result("SUCCESS").build());
        } else {
            eventBus.post(ScanFailedEvent.builder()
                    .deviceId(s.getDeviceId().value()).taskId(s.getTaskId())
                    .discId(s.getDiscId()).driveId(s.getDriveId()).errorCode(result.getErrorCode()).reason(result.getMessage()).build());
        }
    }
}
