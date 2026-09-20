package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskState;
import org.dxy.type.constant.TaskStep;
import org.dxy.type.constant.TaskType;
import org.dxy.type.po.TaskPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface TaskConverter {

    @Mapping(target = "id", source = "taskId", qualifiedByName = "fromTaskId")
    @Mapping(target = "taskType", source = "taskType", qualifiedByName = "fromTaskType")
    @Mapping(target = "status", source = "state", qualifiedByName = "fromTaskState")
    @Mapping(target = "step", source = "currentStep", qualifiedByName = "fromTaskStep")
    @Mapping(target = "discId", source = "discId", qualifiedByName = "fromDiscId")
    @Mapping(target = "driveId", source = "driveId", qualifiedByName = "fromDriveId")
    @Mapping(target = "retryCount", source = "retryCount")
    @Mapping(target = "maxRetryCount", source = "maxRetries")
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    TaskPO toPO(Task task);

    default Task toDomain(TaskPO po) {
        if (po == null) return null;
        return Task.builder()
                .taskId(mapToTaskId(po.getId()))
                .taskType(po.getTaskType() != null ? TaskType.valueOf(po.getTaskType()) : null)
                .state(po.getStatus() != null ? TaskState.valueOf(po.getStatus()) : null)
                .currentStep(po.getStep() != null ? TaskStep.valueOf(po.getStep()) : null)
                .discId(mapToDiscId(po.getDiscId()))
                .driveId(mapToDriveId(po.getDriveId()))
                .errorCode(po.getErrorCode())
                .errorReason(po.getErrorMessage())
                .retryCount(po.getRetryCount() != null ? po.getRetryCount() : 0)
                .maxRetries(po.getMaxRetryCount() != null ? po.getMaxRetryCount() : 3)
                .build();
    }

    @Named("fromTaskId")
    default Long fromTaskId(TaskId taskId) {
        return taskId == null ? null : taskId.value();
    }

    default TaskId mapToTaskId(Long value) {
        return value == null ? null : TaskId.builder().value(value).build();
    }

    @Named("fromTaskType")
    default String fromTaskType(TaskType taskType) {
        return taskType == null ? null : taskType.name();
    }

    @Named("fromTaskState")
    default String fromTaskState(TaskState state) {
        return state == null ? null : state.name();
    }

    @Named("fromTaskStep")
    default String fromTaskStep(TaskStep step) {
        return step == null ? null : step.name();
    }

    @Named("fromDiscId")
    default Long fromDiscId(DiscId discId) {
        return discId == null ? null : discId.value();
    }

    default DiscId mapToDiscId(Long value) {
        return value == null ? null : DiscId.builder().value(value).build();
    }

    @Named("fromDriveId")
    default Long fromDriveId(DriveId driveId) {
        return driveId == null ? null : driveId.value();
    }

    default DriveId mapToDriveId(Long value) {
        return value == null ? null : DriveId.builder().value(value).build();
    }
}