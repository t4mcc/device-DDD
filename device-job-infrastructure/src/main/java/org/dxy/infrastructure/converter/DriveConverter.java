package org.dxy.infrastructure.converter;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.dxy.type.po.DrivePO;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.type.constant.DriveStatus;

@Mapper(componentModel = "spring")
public interface DriveConverter {

    @Mapping(target = "driveId", source = "id", qualifiedByName = "toDriveId")
    @Mapping(target = "status", source = "status", qualifiedByName = "toDriveStatus")
    @Mapping(target = "loadedDiscId", source = "loadedDiscId", qualifiedByName = "toDiscId")
    Drive toDomain(DrivePO po);

    @Mapping(target = "id", source = "driveId", qualifiedByName = "fromDriveId")
    @Mapping(target = "status", source = "status", qualifiedByName = "fromDriveStatus")
    @Mapping(target = "loadedDiscId", source = "loadedDiscId", qualifiedByName = "fromDiscId")
    @Mapping(target = "deviceId", ignore = true)
    @Mapping(target = "driveCode", ignore = true)
    @Mapping(target = "driveName", ignore = true)
    @Mapping(target = "createBy", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateBy", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    DrivePO toPO(Drive drive);

    @Named("toDriveId")
    default DriveId toDriveId(Long value) {
        return value == null ? null : DriveId.of(value);
    }

    @Named("fromDriveId")
    default Long fromDriveId(DriveId driveId) {
        return driveId == null ? null : driveId.value();
    }

    @Named("toDriveStatus")
    default DriveStatus toDriveStatus(String status) {
        return DriveStatus.valueOf(status);
    }

    @Named("fromDriveStatus")
    default String fromDriveStatus(DriveStatus status) {
        return status.name();
    }

    @Named("toDiscId")
    default DiscId toDiscId(Long value) {
        return value == null ? null : DiscId.of(value);
    }

    @Named("fromDiscId")
    default Long fromDiscId(DiscId discId) {
        return discId == null ? null : discId.value();
    }
}
