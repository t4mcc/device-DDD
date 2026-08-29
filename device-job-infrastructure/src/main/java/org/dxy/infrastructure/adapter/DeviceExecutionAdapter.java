package org.dxy.infrastructure.adapter;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.infrastructure.device.DeviceOperator;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class DeviceExecutionAdapter implements DeviceExecution {

    private final DeviceOperator deviceOperator;

    public DeviceExecutionAdapter(DeviceOperator deviceOperator) {
        this.deviceOperator = deviceOperator;
    }

    @Override
    public DeviceResult moveDisc(BurnId burnId, DiscId discId, DriveId driveId) {
        log.info("移盘: burnId={}, discId={}, driveId={}", burnId.value(), discId.value(), driveId.value());
        return deviceOperator.placeDisc(discId, driveId);
    }

    @Override
    public DeviceResult burn(BurnId burnId, DiscId discId, DriveId driveId) {
        log.info("刻录: burnId={}, discId={}, driveId={}", burnId.value(), discId.value(), driveId.value());
        return deviceOperator.startBurn(driveId);
    }

    @Override
    public DeviceResult returnDisc(BurnId burnId, DiscId discId, DriveId driveId) {
        log.info("还盘: burnId={}, discId={}, driveId={}", burnId.value(), discId.value(), driveId.value());
        return deviceOperator.returnDisc(discId, driveId);
    }
}
