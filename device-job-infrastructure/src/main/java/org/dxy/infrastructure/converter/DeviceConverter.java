package org.dxy.infrastructure.converter;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.dxy.type.po.DevicePO;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;

@Mapper(componentModel = "spring")
public interface DeviceConverter {

    @Mapping(target = "id", source = "deviceId", qualifiedByName = "fromDeviceId")
    @Mapping(target = "deviceCode", source = "deviceName")
    @Mapping(target = "status", constant = "ONLINE")
    @Mapping(target = "createBy", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateBy", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    DevicePO toPO(Device device);

    default Device toDomain(DevicePO po) {
        return Device.load(
                DeviceId.of(po.getId()),
                po.getDeviceName(),
                po.getHost(),
                po.getPort()
        );
    }

    @Named("fromDeviceId")
    default Long fromDeviceId(DeviceId deviceId) {
        return deviceId == null ? null : deviceId.value();
    }
}
