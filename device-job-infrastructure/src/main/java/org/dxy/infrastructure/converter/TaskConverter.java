package org.dxy.infrastructure.converter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskCode;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Component;

/**
 * 转换器：Task 聚合 <-> TaskPO；任务参数统一由 spec JSON 表达。
 */
@Component
@RequiredArgsConstructor
public class TaskConverter {

    private final TaskSpecCodec taskSpecCodec;

    public TaskPO toPO(Task task) {
        return TaskPO.builder()
                .id(task.getTaskId().value())
                .taskType(task.getTaskType() != null ? task.getTaskType().name() : null)
                .taskCode(task.getTaskCode() != null ? task.getTaskCode().value() : null)
                .spec(taskSpecCodec.encode(task.getSpec()))
                .status(task.getStatus() != null ? task.getStatus().name() : null)
                .build();
    }

    public Task toDomain(TaskPO po) {
        if (po == null) {
            return null;
        }
        TaskType taskType = po.getTaskType() != null ? TaskType.valueOf(po.getTaskType()) : null;
        return Task.builder()
                .taskId(TaskId.builder().value(po.getId()).build())
                .taskCode(po.getTaskCode() != null ? new TaskCode(po.getTaskCode()) : null)
                .spec(taskSpecCodec.decode(po.getSpec(), taskType))
                .status(po.getStatus() != null ? TaskStatus.valueOf(po.getStatus()) : null)
                .build();
    }
}
