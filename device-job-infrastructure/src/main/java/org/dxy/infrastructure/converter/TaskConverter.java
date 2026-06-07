package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TaskType;
import org.dxy.type.po.TaskPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface TaskConverter {

    @Mapping(target = "id", source = "taskId", qualifiedByName = "fromTaskId")
    @Mapping(target = "deviceId", source = "deviceId", qualifiedByName = "fromDeviceId")
    @Mapping(target = "errorMessage", source = "errorReason")
    @Mapping(target = "taskName", ignore = true)
    @Mapping(target = "taskDescription", ignore = true)
    @Mapping(target = "assignedResourceId", ignore = true)
    @Mapping(target = "result", ignore = true)
    @Mapping(target = "retryCount", ignore = true)
    @Mapping(target = "maxRetryCount", ignore = true)
    @Mapping(target = "createBy", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateBy", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    TaskPO toPO(Task task);

    default Task toDomain(TaskPO po) {
        return Task.load(
                mapToTaskId(po.getId()),
                po.getTaskType() != null ? TaskType.valueOf(po.getTaskType()) : null,
                po.getStatus() != null ? TaskStatus.valueOf(po.getStatus()) : TaskStatus.NEW,
                mapToDeviceId(po.getDeviceId()),
                po.getErrorCode(),
                po.getErrorMessage()
        );
    }

    @Named("fromTaskId")
    default Long fromTaskId(TaskId value) {
        return value == null ? null : value.value();
    }

    @Named("fromDeviceId")
    default Long fromDeviceId(DeviceId value) {
        return value == null ? null : value.value();
    }

    default TaskId mapToTaskId(Long value) {
        return value == null ? null : TaskId.of(value);
    }

    default DeviceId mapToDeviceId(Long value) {
        return value == null ? null : DeviceId.of(value);
    }
}
