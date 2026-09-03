package org.dxy.infrastructure.converter;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.dxy.type.po.DiscPO;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.type.constant.DiscStatus;

@Mapper(componentModel = "spring")
public interface DiscMapper {

    @Named("toDisc")
    default Disc toDomain(DiscPO po) {
        if (po == null) return null;
        return Disc.builder()
                .discId(po.getId() != null ? DiscId.of(po.getId()) : null)
                .status(po.getStatus() != null ? DiscStatus.valueOf(po.getStatus()) : null)
                .deviceId(po.getDeviceId() != null ? DeviceId.of(po.getDeviceId()) : null)
                .magazineId(po.getMagazineId() != null ? MagazineId.of(po.getMagazineId()) : null)
                .currentDriveId(po.getCurrentDriveId() != null ? DriveId.of(po.getCurrentDriveId()) : null)
                .build();
    }

    @Named("toPO")
    default DiscPO toPO(Disc disc) {
        if (disc == null) return null;
        return DiscPO.builder()
                .id(disc.getDiscId() != null ? disc.getDiscId().value() : null)
                .status(disc.getStatus() != null ? disc.getStatus().name() : null)
                .deviceId(disc.getDeviceId() != null ? disc.getDeviceId().value() : null)
                .magazineId(disc.getMagazineId() != null ? disc.getMagazineId().value() : null)
                .currentDriveId(disc.getCurrentDriveId() != null ? disc.getCurrentDriveId().value() : null)
                .build();
    }

    @Named("toDiscId")
    default DiscId toDiscId(Long value) {
        return value == null ? null : DiscId.of(value);
    }

    @Named("fromDiscId")
    default Long fromDiscId(DiscId discId) {
        return discId == null ? null : discId.value();
    }

    @Named("toDiscStatus")
    default DiscStatus toDiscStatus(String status) {
        return DiscStatus.valueOf(status);
    }

    @Named("fromDiscStatus")
    default String fromDiscStatus(DiscStatus status) {
        return status.name();
    }

    @Named("toDeviceId")
    default DeviceId toDeviceId(Long value) {
        return value == null ? null : DeviceId.of(value);
    }

    @Named("fromDeviceId")
    default Long fromDeviceId(DeviceId deviceId) {
        return deviceId == null ? null : deviceId.value();
    }

    @Named("toMagazineId")
    default MagazineId toMagazineId(Long value) {
        return value == null ? null : MagazineId.of(value);
    }

    @Named("fromMagazineId")
    default Long fromMagazineId(MagazineId magazineId) {
        return magazineId == null ? null : magazineId.value();
    }

    @Named("toDriveId")
    default DriveId toDriveId(Long value) {
        return value == null ? null : DriveId.of(value);
    }

    @Named("fromDriveId")
    default Long fromDriveId(DriveId driveId) {
        return driveId == null ? null : driveId.value();
    }
}
