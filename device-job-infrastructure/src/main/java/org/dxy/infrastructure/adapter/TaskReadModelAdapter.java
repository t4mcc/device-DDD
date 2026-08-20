package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.TaskReadModelPort;
import org.dxy.domain.model.vo.ResourceAllocation;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.infrastructure.service.TaskReadService;
import org.dxy.type.po.TaskReadPO;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskReadModelAdapter implements TaskReadModelPort {

    private final TaskReadService taskReadService;
    private final IdGenerator idGenerator;

    @Override
    public void saveCreated(TaskId taskId, String taskType) {
        long id = taskId.value();
        log.info("[ReadModel] 任务创建: id={}, type={}", id, taskType);

        TaskReadPO group = TaskReadPO.builder()
                .id(id)
                .taskGroupId(id)
                .taskName(taskType + "-" + id)
                .taskType(taskType)
                .status("INIT")
                .level(1)
                .sortOrder(0)
                .build();
        taskReadService.save(group);
    }

    @Override
    public void saveResourcesAllocated(TaskId taskId, ResourceAllocation allocation, String taskType) {
        long id = taskId.value();
        log.info("[ReadModel] 资源分配: taskId={}", id);

        Long discId = allocation.discId() != null ? allocation.discId().value() : null;
        Long driveId = allocation.driveId() != null ? allocation.driveId().value() : null;

        TaskReadPO group = taskReadService.findById(id);
        if (group != null) {
            group.setStatus("READY");
            group.setDiscId(discId);
            group.setDriveId(driveId);
            taskReadService.update(group);
        }

        TaskReadPO moveSub = TaskReadPO.builder()
                .id(idGenerator.generateId())
                .taskGroupId(id)
                .parentId(id)
                .taskName("移盘")
                .taskType(taskType)
                .stepCode("MOVE_IN")
                .status("RUNNING")
                .discId(discId)
                .driveId(driveId)
                .level(2)
                .sortOrder(1)
                .build();
        taskReadService.save(moveSub);
    }

    @Override
    public void saveMovingCompleted(TaskId taskId) {
        log.info("[ReadModel] 移盘完成: taskId={}", taskId.value());

        List<TaskReadPO> children = taskReadService.findByGroupId(taskId.value());
        for (TaskReadPO child : children) {
            if (child.getParentId() != null && "MOVE_IN".equals(child.getStepCode())) {
                child.setStatus("COMPLETED");
                taskReadService.update(child);
            }
        }
    }

    @Override
    public void saveBurnStarted(TaskId taskId, String taskType) {
        log.info("[ReadModel] 刻录开始: taskId={}", taskId.value());

        TaskReadPO group = taskReadService.findById(taskId.value());
        Long discId = group != null ? group.getDiscId() : null;
        Long driveId = group != null ? group.getDriveId() : null;

        TaskReadPO sub = TaskReadPO.builder()
                .id(idGenerator.generateId())
                .taskGroupId(taskId.value())
                .parentId(taskId.value())
                .taskName("刻录")
                .taskType(taskType)
                .stepCode("BURN")
                .status("RUNNING")
                .discId(discId)
                .driveId(driveId)
                .level(2)
                .sortOrder(2)
                .build();
        taskReadService.save(sub);
    }

    @Override
    public void saveBurnCompleted(TaskId taskId) {
        log.info("[ReadModel] 刻录完成: taskId={}", taskId.value());

        List<TaskReadPO> children = taskReadService.findByGroupId(taskId.value());
        for (TaskReadPO child : children) {
            if (child.getParentId() != null && "BURN".equals(child.getStepCode())) {
                child.setStatus("COMPLETED");
                taskReadService.update(child);
            }
        }
    }

    @Override
    public void saveReturnCompleted(TaskId taskId, String taskType) {
        log.info("[ReadModel] 还盘完成: taskId={}", taskId.value());

        TaskReadPO group = taskReadService.findById(taskId.value());
        Long discId = group != null ? group.getDiscId() : null;
        Long driveId = group != null ? group.getDriveId() : null;

        TaskReadPO sub = TaskReadPO.builder()
                .id(idGenerator.generateId())
                .taskGroupId(taskId.value())
                .parentId(taskId.value())
                .taskName("还盘")
                .taskType(taskType)
                .stepCode("MOVE_OUT")
                .status("COMPLETED")
                .discId(discId)
                .driveId(driveId)
                .level(2)
                .sortOrder(3)
                .build();
        taskReadService.save(sub);
    }

    @Override
    public void updateGroupStatus(TaskId taskId, String status) {
        log.info("[ReadModel] 更新状态: taskId={}, status={}", taskId.value(), status);

        TaskReadPO group = taskReadService.findById(taskId.value());
        if (group == null) {
            log.warn("[ReadModel] 未找到组节点: id={}", taskId.value());
            return;
        }
        group.setStatus(status);
        taskReadService.update(group);
    }
}
