package org.dxy.infrastructure.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.saga.event.ResourcesAllocatedEvent;
import org.dxy.domain.event.disc.DiscLoadedToDriveEvent;
import org.dxy.domain.event.disc.DiscReturnedToSlotEvent;
import org.dxy.domain.event.drive.DriveCompletedEvent;
import org.dxy.domain.event.drive.DriveLoadedEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskCreatedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.event.task.TaskStartedEvent;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.infrastructure.service.TaskReadService;
import org.dxy.type.constant.TaskType;
import org.dxy.type.po.TaskReadPO;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskReadSyncListener {

    private final TaskReadService taskReadService;
    private final IdGenerator idGenerator;

    @Subscribe
    public void on(TaskCreatedEvent event) {
        long taskId = event.taskId().value();
        log.info("[ReadModel] 任务创建: id={}, type={}", taskId, event.taskType());

        TaskReadPO group = TaskReadPO.builder()
                .id(taskId)
                .taskGroupId(taskId)
                .taskName(event.taskType().name() + "-" + taskId)
                .taskType(event.taskType().name())
                .status("INIT")
                .deviceId(null)
                .level(1)
                .sortOrder(0)
                .build();
        taskReadService.save(group);
    }

    @Subscribe
    public void on(ResourcesAllocatedEvent event) {
        long taskId = event.taskId().value();
        log.info("[ReadModel] 资源分配: taskId={}", taskId);
        Long discId = event.discId() != null ? event.discId().value() : null;
        Long driveId = event.driveId() != null ? event.driveId().value() : null;

        TaskReadPO group = taskReadService.findById(taskId);
        if (group != null) {
            group.setStatus("READY");
            group.setDiscId(discId);
            group.setDriveId(driveId);
            taskReadService.update(group);
        }

        if (event.taskType() == TaskType.CLEANUP) {
            return;
        }

        TaskReadPO moveSub = TaskReadPO.builder()
                .id(idGenerator.generateId())
                .taskGroupId(taskId)
                .parentId(taskId)
                .taskName("移盘")
                .taskType(event.taskType().name())
                .stepCode("MOVE_IN")
                .status("RUNNING")
                .discId(discId)
                .driveId(driveId)
                .level(2)
                .sortOrder(1)
                .build();
        taskReadService.save(moveSub);
    }

    @Subscribe
    public void on(DiscLoadedToDriveEvent event) {
        log.info("[ReadModel] 光盘装载: discId={}, driveId={}, robotId={}",
                event.discId().value(), event.driveId().value(), event.robotId());
        long taskId = event.taskId().value();
        Long robotId = event.robotId() != null ? event.robotId().value() : null;

        TaskReadPO group = taskReadService.findById(taskId);
        if (group != null) {
            group.setRobotId(robotId);
            taskReadService.update(group);
        }

        List<TaskReadPO> children = taskReadService.findByGroupId(taskId);
        for (TaskReadPO child : children) {
            if (child.getParentId() != null && "MOVE_IN".equals(child.getStepCode())) {
                child.setRobotId(robotId);
                child.setStatus("COMPLETED");
                taskReadService.update(child);
            }
        }
    }

    @Subscribe
    public void on(DriveLoadedEvent event) {
        long taskId = event.taskId().value();
        log.info("[ReadModel] 光驱装载（刻录开始）: taskId={}", taskId);
        Long discId = event.discId() != null ? event.discId().value() : null;
        Long driveId = event.driveId() != null ? event.driveId().value() : null;

        TaskReadPO sub = TaskReadPO.builder()
                .id(idGenerator.generateId())
                .taskGroupId(taskId)
                .parentId(taskId)
                .taskName("刻录")
                .taskType(event.taskType().name())
                .stepCode("BURN")
                .status("RUNNING")
                .discId(discId)
                .driveId(driveId)
                .level(2)
                .sortOrder(2)
                .build();
        taskReadService.save(sub);
    }

    @Subscribe
    public void on(DriveCompletedEvent event) {
        long taskId = event.taskId().value();
        log.info("[ReadModel] 刻录完成: taskId={}", taskId);

        List<TaskReadPO> children = taskReadService.findByGroupId(taskId);
        for (TaskReadPO child : children) {
            if (child.getParentId() != null && "BURN".equals(child.getStepCode())) {
                child.setStatus("COMPLETED");
                taskReadService.update(child);
            }
        }
    }

    @Subscribe
    public void on(DiscReturnedToSlotEvent event) {
        long taskId = event.taskId().value();
        log.info("[ReadModel] 还盘完成: taskId={}", taskId);

        Long discId = event.discId() != null ? event.discId().value() : null;
        TaskReadPO group = taskReadService.findById(taskId);
        Long driveId = group != null ? group.getDriveId() : null;

        TaskReadPO sub = TaskReadPO.builder()
                .id(idGenerator.generateId())
                .taskGroupId(taskId)
                .parentId(taskId)
                .taskName("还盘")
                .taskType(event.taskType().name())
                .stepCode("MOVE_OUT")
                .status("COMPLETED")
                .discId(discId)
                .driveId(driveId)
                .level(2)
                .sortOrder(3)
                .build();
        taskReadService.save(sub);
    }

    @Subscribe
    public void on(TaskStartedEvent
                               event) {
        log.info("[ReadModel] 任务开始: taskId={}", event.taskId().value());
        updateGroup(event.taskId().value(), "RUNNING");
    }

    @Subscribe
    public void on(TaskCompletedEvent event) {
        log.info("[ReadModel] 任务完成: taskId={}", event.taskId().value());
        updateGroup(event.taskId().value(), "COMPLETED");
    }

    @Subscribe
    public void on(TaskFailedEvent event) {
        log.info("[ReadModel] 任务失败: taskId={}", event.taskId().value());
        updateGroup(event.taskId().value(), "FAILED");
    }

    private void updateGroup(long taskId, String status) {
        TaskReadPO group = taskReadService.findById(taskId);
        if (group == null) {
            log.warn("[ReadModel] 未找到组节点: id={}", taskId);
            return;
        }
        group.setStatus(status);
        taskReadService.update(group);
    }
}
