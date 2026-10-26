package org.dxy.infrastructure.listener;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.event.exec.BurnStartedEvent;
import org.dxy.domain.event.exec.MigrationCompletedEvent;
import org.dxy.domain.event.exec.MigrationStartedEvent;
import org.dxy.domain.event.exec.ScanCompletedEvent;
import org.dxy.domain.event.exec.ScanStartedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.ReturnStartedEvent;
import org.dxy.domain.event.task.BurnTaskCreatedEvent;
import org.dxy.domain.event.task.ClearDriveFaultTaskCreatedEvent;
import org.dxy.domain.event.task.ClearRobotFaultTaskCreatedEvent;
import org.dxy.domain.event.task.CloseMagazineTaskCreatedEvent;
import org.dxy.domain.event.task.EjectTrayTaskCreatedEvent;
import org.dxy.domain.event.task.HomeDrumTaskCreatedEvent;
import org.dxy.domain.event.task.HomeRobotArmTaskCreatedEvent;
import org.dxy.domain.event.task.MigrateTaskCreatedEvent;
import org.dxy.domain.event.task.MoveRobotArmTaskCreatedEvent;
import org.dxy.domain.event.task.OpenMagazineTaskCreatedEvent;
import org.dxy.domain.event.task.PickDiscTaskCreatedEvent;
import org.dxy.domain.event.task.PlaceDiscTaskCreatedEvent;
import org.dxy.domain.event.task.RetractTrayTaskCreatedEvent;
import org.dxy.domain.event.task.RotateDrumTaskCreatedEvent;
import org.dxy.domain.event.task.MoveTaskCreatedEvent;
import org.dxy.domain.event.task.ScanTaskCreatedEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.event.task.TaskStartedEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;
import org.dxy.infrastructure.dao.mapper.TaskStatusViewMapper;
import org.dxy.type.po.TaskStatusViewPO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 任务台账读模型投影（TaskStatusView）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskStatusViewListener implements EventListener<BurnTaskCreatedEvent> {

    private final TaskStatusViewMapper mapper;

    @Subscribe
    @Override
    public void on(BurnTaskCreatedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setTaskType("BURN");
            po.setDriveId(event.targetDriveId() != null ? event.targetDriveId().value() : null);
            po.setStatus("PENDING");
            po.setCurrentStep("PREPARE");
        });
    }

    @Subscribe
    public void on(ScanTaskCreatedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setTaskType("SCAN");
            po.setDriveId(event.targetDriveId() != null ? event.targetDriveId().value() : null);
            po.setStatus("PENDING");
            po.setCurrentStep("PREPARE");
        });
    }

    @Subscribe
    public void on(MigrateTaskCreatedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setTaskType("MIGRATE");
            po.setDriveId(event.targetDriveId() != null ? event.targetDriveId().value() : null);
            po.setStatus("PENDING");
            po.setCurrentStep("PREPARE");
        });
    }

    @Subscribe
    public void on(MoveTaskCreatedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setTaskType("MOVE");
            po.setStatus("PENDING");
            po.setCurrentStep("PREPARE");
        });
    }

    @Subscribe
    public void on(OpenMagazineTaskCreatedEvent event) {
        deviceActionCreated(event.taskId(), TaskType.OPEN_MAGAZINE, null, null);
    }

    @Subscribe
    public void on(CloseMagazineTaskCreatedEvent event) {
        deviceActionCreated(event.taskId(), TaskType.CLOSE_MAGAZINE, null, null);
    }

    @Subscribe
    public void on(PickDiscTaskCreatedEvent event) {
        deviceActionCreated(event.taskId(), TaskType.PICK_DISC,
                event.discId() != null ? event.discId().value() : null, null);
    }

    @Subscribe
    public void on(PlaceDiscTaskCreatedEvent event) {
        deviceActionCreated(event.taskId(), TaskType.PLACE_DISC,
                event.discId() != null ? event.discId().value() : null,
                event.driveId() != null ? event.driveId().value() : null);
    }

    @Subscribe
    public void on(EjectTrayTaskCreatedEvent event) {
        deviceActionCreated(event.taskId(), TaskType.EJECT_TRAY, null, event.driveId().value());
    }

    @Subscribe
    public void on(RetractTrayTaskCreatedEvent event) {
        deviceActionCreated(event.taskId(), TaskType.RETRACT_TRAY, null, event.driveId().value());
    }

    @Subscribe
    public void on(RotateDrumTaskCreatedEvent event) {
        deviceActionCreated(event.taskId(), TaskType.ROTATE_DRUM, null, null);
    }

    @Subscribe
    public void on(HomeDrumTaskCreatedEvent event) {
        deviceActionCreated(event.taskId(), TaskType.HOME_DRUM, null, null);
    }

    @Subscribe
    public void on(MoveRobotArmTaskCreatedEvent event) {
        deviceActionCreated(event.taskId(), TaskType.MOVE_ROBOT_ARM, null, null);
    }

    @Subscribe
    public void on(HomeRobotArmTaskCreatedEvent event) {
        deviceActionCreated(event.taskId(), TaskType.HOME_ROBOT_ARM, null, null);
    }

    @Subscribe
    public void on(ClearRobotFaultTaskCreatedEvent event) {
        deviceActionCreated(event.taskId(), TaskType.CLEAR_ROBOT_FAULT, null, null);
    }

    @Subscribe
    public void on(ClearDriveFaultTaskCreatedEvent event) {
        deviceActionCreated(event.taskId(), TaskType.CLEAR_DRIVE_FAULT, null, event.driveId().value());
    }

    @Subscribe
    public void on(TaskStartedEvent event) {
        upsert(event.taskId().value(), po -> po.setStatus("RUNNING"));
    }

    @Subscribe
    public void on(DiscPickedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setDiscId(event.discId().value());
            po.setCurrentStep("LOAD");
            po.setRobotActions(appendAction(po.getRobotActions(), "PICK:" + event.discId().value()));
        });
    }

    @Subscribe
    public void on(BurnStartedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setDiscId(event.discId().value());
            po.setDriveId(event.driveId().value());
            po.setCurrentStep("EXECUTE");
            po.setStatus("RUNNING");
        });
    }

    @Subscribe
    public void on(ScanStartedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setDiscId(event.discId().value());
            po.setDriveId(event.driveId().value());
            po.setCurrentStep("EXECUTE");
            po.setStatus("RUNNING");
        });
    }

    @Subscribe
    public void on(MigrationStartedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setDiscId(event.discId().value());
            po.setDriveId(event.driveId().value());
            po.setCurrentStep("EXECUTE");
            po.setStatus("RUNNING");
        });
    }

    @Subscribe
    public void on(ReturnStartedEvent event) {
        upsert(event.taskId().value(), po -> po.setCurrentStep("RETURN"));
    }

    @Subscribe
    public void on(BurnCompletedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setCurrentStep("RETURN");
            po.setResult(event.result());
        });
    }

    @Subscribe
    public void on(ScanCompletedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setCurrentStep("RETURN");
            po.setResult(event.result());
        });
    }

    @Subscribe
    public void on(MigrationCompletedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setCurrentStep("RETURN");
            po.setResult(event.result());
        });
    }

    @Subscribe
    public void on(TaskCompletedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setStatus("SUCCESS");
            po.setCurrentStep("CLOSED");
            if (event.result() != null) {
                po.setResult(event.result());
            }
        });
    }

    @Subscribe
    public void on(TaskFailedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setStatus("FAILED");
            po.setResult(event.errorCode() + ": " + event.errorReason());
        });
    }

    @Subscribe
    public void on(TaskCancelledEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setStatus("CANCELLED");
            po.setCurrentStep("CLOSED");
        });
    }

    private String appendAction(String existing, String action) {
        return existing == null || existing.isBlank() ? action : existing + "|" + action;
    }

    private void deviceActionCreated(TaskId taskId, TaskType taskType, Long discId, Long driveId) {
        upsert(taskId.value(), po -> {
            po.setTaskType(taskType.name());
            po.setDiscId(discId);
            po.setDriveId(driveId);
            po.setStatus("PENDING");
            po.setCurrentStep("PREPARE");
        });
    }

    private void upsert(Long taskId, java.util.function.Consumer<TaskStatusViewPO> mutator) {
        QueryWrapper<TaskStatusViewPO> wrapper = new QueryWrapper<>();
        wrapper.eq("task_id", taskId);
        TaskStatusViewPO existing = mapper.selectOne(wrapper);
        TaskStatusViewPO po = existing != null ? existing : TaskStatusViewPO.builder().taskId(taskId).build();
        mutator.accept(po);
        po.setUpdateTime(LocalDateTime.now());
        if (existing == null) {
            po.setCreateTime(LocalDateTime.now());
            mapper.insert(po);
        } else {
            mapper.updateById(po);
        }
        log.info("[TaskStatusView] 投影更新 | taskId={}, status={}, step={}", taskId, po.getStatus(), po.getCurrentStep());
    }
}
