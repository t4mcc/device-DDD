package org.dxy.infrastructure.converter;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.dxy.type.po.DrivePO;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.DiscId;

@Mapper(componentModel = "spring")
public interface DriveMapper {

    @Mapping(target = "driveId", source = "id", qualifiedByName = "toDriveId")
    @Mapping(target = "loadedDiscId", ignore = true)
    Drive toDomain(DrivePO po);

    @Mapping(target = "id", source = "driveId", qualifiedByName = "fromDriveId")
    @Mapping(target = "status", expression = "java(drive.isIdle() ? \"IDLE\" : \"BUSY\")")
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
}
