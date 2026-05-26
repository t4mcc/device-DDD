package org.dxy.infrastructure.device;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class DefaultDeviceOperator implements DeviceOperator {

    @Override
    public DeviceResult placeDisc(DiscId discId, DriveId driveId) {
        log.info("[设备] 移盘: discId={}, driveId={}", discId, driveId);
        // TODO: 调用真实设备 SDK/API
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult startBurn(DriveId driveId) {
        log.info("[设备] 刻录: driveId={}", driveId);
        // TODO: 调用真实设备 SDK/API
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult returnDisc(DiscId discId, DriveId driveId) {
        log.info("[设备] 还盘: discId={}, driveId={}", discId, driveId);
        // TODO: 调用真实设备 SDK/API
        return DeviceResult.ok();
    }
}
