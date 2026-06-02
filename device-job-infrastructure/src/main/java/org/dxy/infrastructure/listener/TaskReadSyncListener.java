package org.dxy.infrastructure.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.burn.*;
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

        // group node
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

        // sub-task templates by task type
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
    public void on(DiscMoveSucceededEvent event) {
        log.info("[ReadModel] 移盘成功: taskId={}", event.taskId().value());
        updateSubTask(event.taskId().value(), "MOVE_IN", "SUCCESS", null);
        updateGroup(event.taskId().value(), "RUNNING");
    }

    @Subscribe
    public void on(DiscMoveFailedEvent event) {
        log.info("[ReadModel] 移盘失败: taskId={}", event.taskId().value());
        updateSubTask(event.taskId().value(), "MOVE_IN", "FAILED", event.errorReason());
        updateGroup(event.taskId().value(), "FAILED");
    }

    @Subscribe
    public void on(BurnSucceededEvent event) {
        log.info("[ReadModel] 刻录成功: taskId={}", event.taskId().value());
        updateSubTask(event.taskId().value(), "BURN", "SUCCESS", null);
    }

    @Subscribe
    public void on(BurnFailedEvent event) {
        log.info("[ReadModel] 刻录失败: taskId={}", event.taskId().value());
        updateSubTask(event.taskId().value(), "BURN", "FAILED", event.errorReason());
        updateGroup(event.taskId().value(), "FAILED");
    }

    @Subscribe
    public void on(MigrateSucceededEvent event) {
        log.info("[ReadModel] 迁移成功: taskId={}", event.taskId().value());
        // 回迁子任务标记为进行中（数据迁移完成，等待还盘）
        updateSubTask(event.taskId().value(), "MIGRATE", "RUNNING", null);
    }

    @Subscribe
    public void on(MigrateFailedEvent event) {
        log.info("[ReadModel] 迁移失败: taskId={}", event.taskId().value());
        updateSubTask(event.taskId().value(), "MIGRATE", "FAILED", event.errorReason());
        updateGroup(event.taskId().value(), "FAILED");
    }

    @Subscribe
    public void on(DiscReturnSucceededEvent event) {
        log.info("[ReadModel] 还盘成功: taskId={}, type={}", event.taskId().value(), event.taskType());
        if (event.taskType() == TaskType.MIGRATE) {
            updateSubTask(event.taskId().value(), "MIGRATE", "SUCCESS", null);
        } else {
            updateSubTask(event.taskId().value(), "MOVE_OUT", "SUCCESS", null);
        }
        updateGroup(event.taskId().value(), "COMPLETED");
    }

    @Subscribe
    public void on(DiscReturnFailedEvent event) {
        log.info("[ReadModel] 还盘失败: taskId={}", event.taskId().value());
        if (event.taskType() == TaskType.MIGRATE) {
            updateSubTask(event.taskId().value(), "MIGRATE", "FAILED", event.errorReason());
        } else {
            updateSubTask(event.taskId().value(), "MOVE_OUT", "FAILED", event.errorReason());
        }
        updateGroup(event.taskId().value(), "FAILED");
    }

    @Subscribe
    public void on(CleanSucceededEvent event) {
        log.info("[ReadModel] 清理完成: taskId={}", event.taskId().value());
        updateSubTask(event.taskId().value(), "CLEAN", "SUCCESS", null);
        updateGroup(event.taskId().value(), "COMPLETED");
    }

    @Subscribe
    public void on(CleanFailedEvent event) {
        log.info("[ReadModel] 清理失败: taskId={}", event.taskId().value());
        updateSubTask(event.taskId().value(), "CLEAN", "FAILED", event.errorReason());
        updateGroup(event.taskId().value(), "FAILED");
    }

    private void updateSubTask(long groupId, String stepCode, String status, String error) {
        TaskReadPO node = taskReadService.findByGroupIdAndStepCode(groupId, stepCode);
        if (node == null) {
            log.warn("[ReadModel] 未找到子节点: groupId={}, stepCode={}", groupId, stepCode);
            return;
        }
        node.setStatus(status);
        node.setErrorMessage(error);
        taskReadService.update(node);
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
                list.add(new SubTemplate("移盘", "MOVE_IN"));
                list.add(new SubTemplate("刻录", "BURN"));
                list.add(new SubTemplate("回迁", "MOVE_OUT"));
                break;
            case MIGRATE:
                list.add(new SubTemplate("移盘", "MOVE_IN"));
                list.add(new SubTemplate("刻录", "BURN"));
                list.add(new SubTemplate("回迁", "MIGRATE"));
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
