package org.dxy.infrastructure.converter;

import org.dxy.api.po.TaskPO;
import org.dxy.domain.constant.TaskStatus;
import org.dxy.domain.constant.TaskType;
import org.dxy.domain.model.aggregate.TaskAggregate;
import org.dxy.domain.model.vo.ResourceId;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 任务转换器
 * @author dxy
 * @createTime 2026/1/28 23:05
 */
public class TaskConverter {

    public static TaskPO toTaskPO(TaskAggregate taskAggregate) {
        if (taskAggregate == null) {
            return null;
        }
        
        return TaskPO.builder()
                .id(taskAggregate.getId() != null ? taskAggregate.getId().getValue() : null)
                .taskName(taskAggregate.getTaskName())
                .taskDescription(taskAggregate.getTaskDescription())
                .taskType(taskAggregate.getTaskType().getCode())
                .status(taskAggregate.getStatus().name())
                .assignedResourceId(taskAggregate.getAssignedResourceId() != null ? taskAggregate.getAssignedResourceId().getValue() : null)
                .result(taskAggregate.getResult())
                .errorMessage(taskAggregate.getErrorMessage())
                .errorCode(taskAggregate.getErrorCode())
                .retryCount(taskAggregate.getRetryCount())
                .maxRetryCount(taskAggregate.getMaxRetryCount())
                .build();
    }

    public static TaskAggregate toTask(TaskPO taskPO) {
        if (taskPO == null) {
            return null;
        }

        TaskAggregate taskAggregate = TaskAggregate.builder()
                .id(TaskId.of(taskPO.getId()))
                .taskName(taskPO.getTaskName())
                .taskDescription(taskPO.getTaskDescription())
                .taskType(TaskType.of(taskPO.getTaskType()))
                .status(TaskStatus.valueOf(taskPO.getStatus()))
                .build();


        if (taskPO.getAssignedResourceId() != null) {
            taskAggregate.setAssignedResourceId(ResourceId.of(taskPO.getAssignedResourceId()));
        }
        
        taskAggregate.setResult(taskPO.getResult());
        taskAggregate.setErrorMessage(taskPO.getErrorMessage());
        taskAggregate.setErrorCode(taskPO.getErrorCode());
        taskAggregate.setRetryCount(taskPO.getRetryCount() != null ? taskPO.getRetryCount() : 0);
        taskAggregate.setMaxRetryCount(taskPO.getMaxRetryCount() != null ? taskPO.getMaxRetryCount() : 3);
        
        return taskAggregate;
    }
}