package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Burn;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnStatus;
import org.dxy.type.constant.BurnStep;
import org.dxy.type.po.BurnPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface BurnConverter {

    @Mapping(target = "id", source = "burnId", qualifiedByName = "fromBurnId")
    @Mapping(target = "currentStep", source = "currentStep", qualifiedByName = "fromProcessStep")
    @Mapping(target = "status", source = "status", qualifiedByName = "fromProcessStatus")
    @Mapping(target = "discId", source = "discId", qualifiedByName = "fromDiscId")
    @Mapping(target = "driveId", source = "driveId", qualifiedByName = "fromDriveId")
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    BurnPO toPO(Burn burn);

    default Burn toDomain(BurnPO po) {
        if (po == null) return null;
        return Burn.builder()
                .burnId(mapToBurnId(po.getId()))
                .currentStep(po.getCurrentStep() != null ? BurnStep.valueOf(po.getCurrentStep()) : null)
                .status(po.getStatus() != null ? BurnStatus.valueOf(po.getStatus()) : null)
                .discId(mapToDiscId(po.getDiscId()))
                .driveId(mapToDriveId(po.getDriveId()))
                .errorCode(po.getErrorCode())
                .errorReason(po.getErrorReason())
                .build();
    }

    @Named("fromBurnId")
    default Long fromBurnId(BurnId burnId) {
        return burnId == null ? null : burnId.value();
    }

    default BurnId mapToBurnId(Long value) {
        return value == null ? null : BurnId.of(value);
    }

    @Named("fromProcessStep")
    default String fromProcessStep(BurnStep step) {
        return step == null ? null : step.name();
    }

    @Named("fromProcessStatus")
    default String fromProcessStatus(BurnStatus status) {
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
