package org.dxy.infrastructure.converter;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.dxy.type.po.DevicePO;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.DrivePosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.type.constant.DeviceStatus;

import java.util.ArrayList;

@Mapper(componentModel = "spring")
public interface DeviceConverter {

    @Mapping(target = "id", source = "deviceId", qualifiedByName = "fromDeviceId")
    @Mapping(target = "deviceCode", source = "deviceName")
    @Mapping(target = "status", source = "status", qualifiedByName = "fromDeviceStatus")
    @Mapping(target = "createBy", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateBy", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    DevicePO toPO(Device device);

    default Device toDomain(DevicePO po) {
        if (po == null) return null;
        DeviceStatus status = null;
        if (po.getStatus() != null) {
            try {
                status = DeviceStatus.valueOf(po.getStatus());
            } catch (IllegalArgumentException e) {
                status = DeviceStatus.ONLINE;
            }
        }
        return Device.load(
                DeviceId.builder().value(po.getId()).build(),
                po.getDeviceName(),
                po.getHost(),
                po.getPort(),
                status,
                new ArrayList<>(),
                new ArrayList<>()
        );
    }

    @Named("fromDeviceId")
    default Long fromDeviceId(DeviceId deviceId) {
        return deviceId == null ? null : deviceId.value();
    }

    @Named("fromDeviceStatus")
    default String fromDeviceStatus(DeviceStatus status) {
        return status == null ? null : status.name();
    }
}
