package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.BurnProcess;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.type.constant.ProcessStatus;
import org.dxy.type.constant.ProcessStep;
import org.dxy.type.po.BurnProcessPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface BurnProcessMapper {

    @Mapping(target = "id", source = "processId", qualifiedByName = "fromProcessId")
    @Mapping(target = "currentStep", source = "currentStep", qualifiedByName = "fromProcessStep")
    @Mapping(target = "status", source = "status", qualifiedByName = "fromProcessStatus")
    @Mapping(target = "discId", source = "discId", qualifiedByName = "fromDiscId")
    @Mapping(target = "driveId", source = "driveId", qualifiedByName = "fromDriveId")
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    BurnProcessPO toPO(BurnProcess process);

    default BurnProcess toDomain(BurnProcessPO po) {
        if (po == null) return null;
        return BurnProcess.load(
                mapToProcessId(po.getId()),
                po.getCurrentStep() != null ? ProcessStep.valueOf(po.getCurrentStep()) : null,
                po.getStatus() != null ? ProcessStatus.valueOf(po.getStatus()) : null,
                mapToDiscId(po.getDiscId()),
                mapToDriveId(po.getDriveId()),
                po.getErrorCode(),
                po.getErrorReason()
        );
    }

    @Named("fromProcessId")
    default Long fromProcessId(ProcessId processId) {
        return processId == null ? null : processId.value();
    }

    default ProcessId mapToProcessId(Long value) {
        return value == null ? null : ProcessId.of(value);
    }

    @Named("fromProcessStep")
    default String fromProcessStep(ProcessStep step) {
        return step == null ? null : step.name();
    }

    @Named("fromProcessStatus")
    default String fromProcessStatus(ProcessStatus status) {
        return status == null ? null : status.name();
    }

    @Named("fromDiscId")
    default Long fromDiscId(DiscId discId) {
        return discId == null ? null : discId.value();
    }

    default DiscId mapToDiscId(Long value) {
        return value == null ? null : DiscId.of(value);
    }

    @Named("fromDriveId")
    default Long fromDriveId(DriveId driveId) {
        return driveId == null ? null : driveId.value();
    }

    default DriveId mapToDriveId(Long value) {
        return value == null ? null : DriveId.of(value);
    }
}
