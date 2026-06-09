package org.dxy.infrastructure.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.saga.event.ResourcesAllocatedEvent;
import org.dxy.domain.event.disc.DiscLoadedToDriveEvent;
import org.dxy.domain.event.task.TaskCreatedEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.event.task.TaskStartedEvent;
import org.dxy.infrastructure.service.TaskReadService;
import org.dxy.type.constant.TaskType;
import org.dxy.type.po.TaskReadPO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskReadSyncListener {

    private final TaskReadService taskReadService;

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

        List<SubTemplate> templates = subTemplates(event.taskType());
        for (int i = 0; i < templates.size(); i++) {
            SubTemplate t = templates.get(i);
            TaskReadPO sub = TaskReadPO.builder()
                    .id(taskId * 100 + (i + 1))
                    .taskGroupId(taskId)
                    .parentId(taskId)
                    .taskName(t.name)
                    .taskType(event.taskType().name())
                    .stepCode(t.stepCode)
                    .status("PENDING")
                    .level(2)
                    .sortOrder(i + 1)
                    .build();
            taskReadService.save(sub);
        }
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

        List<TaskReadPO> children = taskReadService.findByGroupId(taskId);
        for (TaskReadPO child : children) {
            if (child.getParentId() != null) {
                child.setDiscId(discId);
                child.setDriveId(driveId);
                taskReadService.update(child);
            }
        }
    }

    @Subscribe
    public void on(DiscLoadedToDriveEvent event) {
        log.info("[ReadModel] 光盘装载: discId={}, driveId={}, robotId={}",
                event.discId().value(), event.driveId().value(), event.robotId());
        Long taskId = event.taskId().value();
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
    public void on(TaskStartedEvent event) {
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

    private static List<SubTemplate> subTemplates(TaskType taskType) {
        List<SubTemplate> list = new ArrayList<>();
        switch (taskType) {
            case BURN:
            case MIGRATE:
                list.add(new SubTemplate("移盘", "MOVE_IN"));
                list.add(new SubTemplate("刻录", "BURN"));
                list.add(new SubTemplate("回迁", "MOVE_OUT"));
                break;
            case CLEANUP:
                list.add(new SubTemplate("清理", "CLEAN"));
                break;
            default:
                break;
        }
        return list;
    }

    private record SubTemplate(String name, String stepCode) {}
}
