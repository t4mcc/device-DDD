package org.dxy.domain.model.saga;

import com.google.common.eventbus.EventBus;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.policy.CompensationPolicy;
import org.dxy.domain.model.policy.StateSyncPolicy;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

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
                       CompensationPolicy compensationPolicy) {
        super(deviceRepository, robotArmRepository, magazineRepository, driveRepository,
                discRepository, taskRepository, deviceExecution, eventBus, stateSyncPolicy, compensationPolicy);
    }

    public void start(Task task) {
        run(task);
    }

    @Override
    protected void executeOnDrive(TaskId taskId, DiscId discId, DriveId driveId) {
        DeviceResult result = deviceExecution.startMigrate(driveId);
        postMigrationStarted(taskId, discId, driveId);
        if (result.isSuccess()) {
            postMigrationCompleted(taskId, discId, "SUCCESS");
        } else {
            postMigrationFailed(taskId, discId, result.getErrorCode(), result.getMessage());
            throw new IllegalStateException("migrate failed: " + result.getMessage());
        }
    }
}
