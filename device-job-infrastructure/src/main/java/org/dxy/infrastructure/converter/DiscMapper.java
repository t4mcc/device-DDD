package org.dxy.infrastructure.converter;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.dxy.type.po.DiscPO;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.type.constant.DiscStatus;

@Mapper(componentModel = "spring")
public interface DiscMapper {

    @Mapping(target = "discId", source = "id", qualifiedByName = "toDiscId")
    @Mapping(target = "status", source = "status", qualifiedByName = "toDiscStatus")
    @Mapping(target = "taskId", ignore = true)
    @Mapping(target = "deviceId", source = "deviceId", qualifiedByName = "toDeviceId")
    @Mapping(target = "magazineId", source = "magazineId", qualifiedByName = "toMagazineId")
    Disc toDomain(DiscPO po);

    @Mapping(target = "id", source = "discId", qualifiedByName = "fromDiscId")
    @Mapping(target = "status", source = "status", qualifiedByName = "fromDiscStatus")
    @Mapping(target = "deviceId", source = "deviceId", qualifiedByName = "fromDeviceId")
    @Mapping(target = "magazineId", source = "magazineId", qualifiedByName = "fromMagazineId")
    @Mapping(target = "discNo", ignore = true)
    @Mapping(target = "discType", ignore = true)
    @Mapping(target = "capacity", ignore = true)
    @Mapping(target = "writable", ignore = true)
    @Mapping(target = "createBy", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateBy", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    DiscPO toPO(Disc disc);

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
}
