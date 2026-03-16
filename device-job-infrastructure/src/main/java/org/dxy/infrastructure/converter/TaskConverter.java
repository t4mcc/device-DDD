package org.dxy.infrastructure.converter;

import org.dxy.api.po.TaskPO;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TaskType;
import org.dxy.domain.model.aggregate.TaskAggregate;
import org.dxy.domain.model.vo.id.ResourceId;
import org.dxy.domain.model.vo.TaskId;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

/**
 * @description 任务转换器
 * @author dxy
 * @createTime 2026/1/28 23:05
 */
@Mapper
public interface TaskConverter {

    TaskConverter INSTANCE = Mappers.getMapper(TaskConverter.class);

    @Mapping(source = "id", target = "id", qualifiedByName = "taskIdToLong")
    @Mapping(source = "taskType", target = "taskType", qualifiedByName = "taskTypeToString")
    @Mapping(source = "status", target = "status", qualifiedByName = "taskStatusToString")
    @Mapping(source = "assignedResourceId", target = "assignedResourceId", qualifiedByName = "resourceIdToLong")
    TaskPO toTaskPO(TaskAggregate taskAggregate);

    @Mapping(source = "id", target = "id", qualifiedByName = "longToTaskId")
    @Mapping(source = "taskType", target = "taskType", qualifiedByName = "stringToTaskType")
    @Mapping(source = "status", target = "status", qualifiedByName = "stringToTaskStatus")
    @Mapping(source = "assignedResourceId", target = "assignedResourceId", qualifiedByName = "longToResourceId")
    @Mapping(source = "retryCount", target = "retryCount", qualifiedByName = "integerWithDefault")
    @Mapping(source = "maxRetryCount", target = "maxRetryCount", qualifiedByName = "maxRetryCountWithDefault")
    TaskAggregate toTask(TaskPO taskPO);

    @Named("taskIdToLong")
    default Long taskIdToLong(TaskId taskId) {
        return taskId != null ? taskId.getValue() : null;
    }

    @Named("longToTaskId")
    default TaskId longToTaskId(Long id) {
        return id != null ? TaskId.of(id) : null;
    }

    @Named("taskTypeToString")
    default String taskTypeToString(TaskType taskType) {
        return taskType != null ? taskType.getCode() : null;
    }

    @Named("stringToTaskType")
    default TaskType stringToTaskType(String taskType) {
        return taskType != null ? TaskType.of(taskType) : null;
    }

    @Named("taskStatusToString")
    default String taskStatusToString(TaskStatus status) {
        return status != null ? status.name() : null;
    }

    @Named("stringToTaskStatus")
    default TaskStatus stringToTaskStatus(String status) {
        return status != null ? TaskStatus.valueOf(status) : null;
    }

    @Named("resourceIdToLong")
    default Long resourceIdToLong(ResourceId resourceId) {
        return resourceId != null ? resourceId.getValue() : null;
    }

    @Named("longToResourceId")
    default ResourceId longToResourceId(Long resourceId) {
        return resourceId != null ? ResourceId.of(resourceId) : null;
    }

    @Named("integerWithDefault")
    default Integer integerWithDefault(Integer value) {
        return value != null ? value : 0;
    }

    @Named("maxRetryCountWithDefault")
    default Integer maxRetryCountWithDefault(Integer value) {
        return value != null ? value : 3;
    }
}