package org.dxy.infrastructure.converter;

import org.dxy.api.po.ResourcePO;
import org.dxy.type.constant.ResourceStatus;
import org.dxy.type.constant.ResourceType;
import org.dxy.domain.model.aggregate.DeviceResourceAggregate;
import org.dxy.domain.model.vo.id.ResourceId;
import org.dxy.domain.model.vo.TaskId;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

/**
 * @description 资源转换器
 * @author dxy
 * @createTime 2026/1/28 23:04
 */
@Mapper
public interface ResourceConverter {

    ResourceConverter INSTANCE = Mappers.getMapper(ResourceConverter.class);

    @Mapping(source = "id", target = "id", qualifiedByName = "resourceIdToLong")
    @Mapping(source = "resourceType", target = "resourceType", qualifiedByName = "resourceTypeToString")
    @Mapping(source = "status", target = "status", qualifiedByName = "resourceStatusToString")
    @Mapping(source = "currentTaskId", target = "currentTaskId", qualifiedByName = "taskIdToLong")
    ResourcePO toResourcePO(DeviceResourceAggregate deviceResourceAggregate);

    @Mapping(source = "id", target = "id", qualifiedByName = "longToResourceId")
    @Mapping(source = "resourceType", target = "resourceType", qualifiedByName = "stringToResourceType")
    @Mapping(source = "status", target = "status", qualifiedByName = "stringToResourceStatus")
    @Mapping(source = "currentTaskId", target = "currentTaskId", qualifiedByName = "longToTaskId")
    DeviceResourceAggregate toResource(ResourcePO resourcePO);

    @Named("resourceIdToLong")
    default Long resourceIdToLong(ResourceId resourceId) {
        return resourceId != null ? resourceId.getValue() : null;
    }

    @Named("longToResourceId")
    default ResourceId longToResourceId(Long id) {
        return id != null ? ResourceId.of(id) : null;
    }

    @Named("resourceTypeToString")
    default String resourceTypeToString(ResourceType resourceType) {
        return resourceType != null ? resourceType.name() : null;
    }

    @Named("stringToResourceType")
    default ResourceType stringToResourceType(String resourceType) {
        return resourceType != null ? ResourceType.valueOf(resourceType) : null;
    }

    @Named("resourceStatusToString")
    default String resourceStatusToString(ResourceStatus status) {
        return status != null ? status.name() : null;
    }

    @Named("stringToResourceStatus")
    default ResourceStatus stringToResourceStatus(String status) {
        return status != null ? ResourceStatus.valueOf(status) : null;
    }

    @Named("taskIdToLong")
    default Long taskIdToLong(TaskId taskId) {
        return taskId != null ? taskId.getValue() : null;
    }

    @Named("longToTaskId")
    default TaskId longToTaskId(Long taskId) {
        return taskId != null ? TaskId.of(taskId) : null;
    }
}