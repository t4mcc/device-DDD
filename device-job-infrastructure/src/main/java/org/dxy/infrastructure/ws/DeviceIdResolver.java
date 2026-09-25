package org.dxy.infrastructure.ws;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;
import org.springframework.stereotype.Component;

/**
 * 事件所属设备解析：优先用事件自带的 deviceId；否则按资源反查（disc/drive 表带 device_id）；
 * robotId/magazineId 等无法反查时返回 null，由发布器回退为"广播给全部订阅会话"。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceIdResolver {

    private final DiscService discService;
    private final DriveService driveService;

    public Long resolve(Long deviceIdFromEvent, Long discId, Long driveId) {
        if (deviceIdFromEvent != null) {
            return deviceIdFromEvent;
        }
        if (discId != null) {
            DiscPO disc = discService.getById(discId);
            if (disc != null && disc.getDeviceId() != null) {
                return disc.getDeviceId();
            }
        }
        if (driveId != null) {
            DrivePO drive = driveService.getById(driveId);
            if (drive != null && drive.getDeviceId() != null) {
                return drive.getDeviceId();
            }
        }
        return null;
    }
}
