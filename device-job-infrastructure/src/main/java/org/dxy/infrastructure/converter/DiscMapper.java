package org.dxy.infrastructure.converter;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.dxy.type.po.DiscPO;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.type.constant.DiscStatus;

@Mapper(componentModel = "spring")
public interface DiscMapper {

    @Mapping(target = "discId", source = "id", qualifiedByName = "toDiscId")
    @Mapping(target = "status", source = "status", qualifiedByName = "toDiscStatus")
    @Mapping(target = "taskId", ignore = true)
    Disc toDomain(DiscPO po);

    @Mapping(target = "id", source = "discId", qualifiedByName = "fromDiscId")
    @Mapping(target = "status", source = "status", qualifiedByName = "fromDiscStatus")
    @Mapping(target = "deviceId", ignore = true)
    @Mapping(target = "magazineId", ignore = true)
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
}
