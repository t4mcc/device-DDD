package org.dxy.infrastructure.adapter;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.Location;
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
    public DeviceResult moveDisc(Location source, Location target, DiscId discId) {
        log.info("移盘: source={}, target={}, discId={}", source.getType(), target.getType(), discId.value());
        return deviceOperator.placeDisc(discId, new DriveId(target.getResourceId()));
    }

    @Override
    public DeviceResult returnDisc(Location source, Location target, DiscId discId) {
        log.info("还盘: source={}, target={}, discId={}", source.getType(), target.getType(), discId.value());
        return deviceOperator.returnDisc(discId, new DriveId(source.getResourceId()));
    }

    @Override
    public DeviceResult burn(DriveId driveId) {
        log.info("刻录: driveId={}", driveId.value());
        return deviceOperator.startBurn(driveId);
    }
}
