package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Migrate;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MigrateId;
import org.dxy.domain.model.vo.id.PolicyId;
import org.dxy.type.constant.MigrateStatus;
import org.dxy.type.constant.MigrateStep;
import org.dxy.type.po.MigratePO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface MigrateConverter {

    @Mapping(target = "id", source = "migrateId", qualifiedByName = "fromMigrateId")
    @Mapping(target = "policyId", source = "policyId", qualifiedByName = "fromPolicyId")
    @Mapping(target = "currentStep", source = "currentStep", qualifiedByName = "fromMigrateStep")
    @Mapping(target = "status", source = "status", qualifiedByName = "fromMigrateStatus")
    @Mapping(target = "discId", source = "discId", qualifiedByName = "fromDiscId")
    @Mapping(target = "driveId", source = "driveId", qualifiedByName = "fromDriveId")
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    MigratePO toPO(Migrate migrate);

    default Migrate toDomain(MigratePO po) {
        if (po == null) return null;
        return Migrate.builder()
                .migrateId(mapToMigrateId(po.getId()))
                .policyId(mapToPolicyId(po.getPolicyId()))
                .currentStep(po.getCurrentStep() != null ? MigrateStep.valueOf(po.getCurrentStep()) : null)
                .status(po.getStatus() != null ? MigrateStatus.valueOf(po.getStatus()) : null)
                .discId(mapToDiscId(po.getDiscId()))
                .driveId(mapToDriveId(po.getDriveId()))
                .errorCode(po.getErrorCode())
                .errorReason(po.getErrorReason())
                .build();
    }

    @Named("fromMigrateId")
    default Long fromMigrateId(MigrateId migrateId) {
        return migrateId == null ? null : migrateId.value();
    }

    default MigrateId mapToMigrateId(Long value) {
        return value == null ? null : MigrateId.of(value);
    }

    @Named("fromPolicyId")
    default Long fromPolicyId(PolicyId policyId) {
        return policyId == null ? null : policyId.value();
    }

    default PolicyId mapToPolicyId(Long value) {
        return value == null ? null : PolicyId.of(value);
    }

    @Named("fromMigrateStep")
    default String fromMigrateStep(MigrateStep step) {
        return step == null ? null : step.name();
    }

    @Named("fromMigrateStatus")
    default String fromMigrateStatus(MigrateStatus status) {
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
