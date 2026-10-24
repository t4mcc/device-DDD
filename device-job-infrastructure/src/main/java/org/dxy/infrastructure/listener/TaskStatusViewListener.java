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
import org.dxy.domain.event.task.DeviceActionTaskCreatedEvent;
import org.dxy.domain.event.task.MigrateTaskCreatedEvent;
import org.dxy.domain.event.task.MoveTaskCreatedEvent;
import org.dxy.domain.event.task.ScanTaskCreatedEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.event.task.TaskStartedEvent;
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
            po.setBusinessSource(event.businessSource());
            po.setDriveId(event.targetDriveId() != null ? event.targetDriveId().value() : null);
            po.setStatus("PENDING");
            po.setCurrentStep("PREPARE");
        });
    }

    @Subscribe
    public void on(ScanTaskCreatedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setTaskType("SCAN");
            po.setBusinessSource(event.businessSource());
            po.setDriveId(event.targetDriveId() != null ? event.targetDriveId().value() : null);
            po.setStatus("PENDING");
            po.setCurrentStep("PREPARE");
        });
    }

    @Subscribe
    public void on(MigrateTaskCreatedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setTaskType("MIGRATE");
            po.setBusinessSource(event.businessSource());
            po.setDriveId(event.targetDriveId() != null ? event.targetDriveId().value() : null);
            po.setStatus("PENDING");
            po.setCurrentStep("PREPARE");
        });
    }

    @Subscribe
    public void on(MoveTaskCreatedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setTaskType("MOVE");
            po.setBusinessSource(event.businessSource());
            po.setStatus("PENDING");
            po.setCurrentStep("PREPARE");
        });
    }

    @Subscribe
    public void on(DeviceActionTaskCreatedEvent event) {
        upsert(event.taskId().value(), po -> {
            po.setTaskType(event.taskType() != null ? event.taskType().name() : null);
            po.setBusinessSource(event.businessSource());
            po.setDiscId(event.discId() != null ? event.discId().value() : null);
            po.setDriveId(event.driveId() != null ? event.driveId().value() : null);
            po.setStatus("PENDING");
            po.setCurrentStep("PREPARE");
        });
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
