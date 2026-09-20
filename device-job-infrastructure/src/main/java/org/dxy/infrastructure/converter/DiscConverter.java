package org.dxy.infrastructure.converter;

import org.mapstruct.Mapper;
import org.mapstruct.Named;
import org.dxy.type.po.DiscPO;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.DiscStatus;

@Mapper(componentModel = "spring")
public interface DiscConverter {

    @Named("toDisc")
    default Disc toDomain(DiscPO po) {
        if (po == null) return null;
        return Disc.builder()
                .discId(po.getId() != null ? DiscId.builder().value(po.getId()).build() : null)
                .status(po.getStatus() != null ? DiscStatus.valueOf(po.getStatus()) : null)
                .deviceId(po.getDeviceId() != null ? DeviceId.builder().value(po.getDeviceId()).build() : null)
                .magazineId(po.getMagazineId())
                .currentDriveId(po.getCurrentDriveId() != null ? DriveId.builder().value(po.getCurrentDriveId()).build() : null)
                .build();
    }

    @Named("toPO")
    default DiscPO toPO(Disc disc) {
        if (disc == null) return null;
        return DiscPO.builder()
                .id(disc.getDiscId() != null ? disc.getDiscId().value() : null)
                .status(disc.getStatus() != null ? disc.getStatus().name() : null)
                .deviceId(disc.getDeviceId() != null ? disc.getDeviceId().value() : null)
                .magazineId(disc.getMagazineId())
                .currentDriveId(disc.getCurrentDriveId() != null ? disc.getCurrentDriveId().value() : null)
                .build();
    }

    @Named("toDiscId")
    default DiscId toDiscId(Long value) {
        return value == null ? null : DiscId.builder().value(value).build();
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
        return value == null ? null : DeviceId.builder().value(value).build();
    }

    @Named("fromDeviceId")
    default Long fromDeviceId(DeviceId deviceId) {
        return deviceId == null ? null : deviceId.value();
    }

    @Named("toDriveId")
    default DriveId toDriveId(Long value) {
        return value == null ? null : DriveId.builder().value(value).build();
    }

    @Named("fromDriveId")
    default Long fromDriveId(DriveId driveId) {
        return driveId == null ? null : driveId.value();
    }
}
