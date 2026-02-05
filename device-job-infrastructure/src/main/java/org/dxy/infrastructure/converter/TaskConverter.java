package org.dxy.infrastructure.converter;

import org.dxy.api.po.TaskPO;
import org.dxy.domain.constant.TaskStatus;
import org.dxy.domain.constant.TaskType;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.ResourceId;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 任务转换器
 * @author dxy
 * @createTime 2026/1/28 23:05
 */
public class TaskConverter {

    public static TaskPO toTaskPO(Task task) {
        if (task == null) {
            return null;
        }
        
        return TaskPO.builder()
                .id(task.getId() != null ? task.getId().getValue() : null)
                .taskName(task.getTaskName())
                .taskDescription(task.getTaskDescription())
                .taskType(task.getTaskType().getCode())
                .status(task.getStatus().name())
                .assignedResourceId(task.getAssignedResourceId() != null ? task.getAssignedResourceId().getValue() : null)
                .result(task.getResult())
                .errorMessage(task.getErrorMessage())
                .errorCode(task.getErrorCode())
                .retryCount(task.getRetryCount())
                .maxRetryCount(task.getMaxRetryCount())
                .build();
    }

    public static Task toTask(TaskPO taskPO) {
        if (taskPO == null) {
            return null;
        }

        Task task = Task.builder()
                .id(TaskId.of(taskPO.getId()))
                .taskName(taskPO.getTaskName())
                .taskDescription(taskPO.getTaskDescription())
                .taskType(TaskType.of(taskPO.getTaskType()))
                .status(TaskStatus.valueOf(taskPO.getStatus()))
                .build();


        if (taskPO.getAssignedResourceId() != null) {
            task.setAssignedResourceId(ResourceId.of(taskPO.getAssignedResourceId()));
        }
        
        task.setResult(taskPO.getResult());
        task.setErrorMessage(taskPO.getErrorMessage());
        task.setErrorCode(taskPO.getErrorCode());
        task.setRetryCount(taskPO.getRetryCount() != null ? taskPO.getRetryCount() : 0);
        task.setMaxRetryCount(taskPO.getMaxRetryCount() != null ? taskPO.getMaxRetryCount() : 3);
        
        return task;
    }
}