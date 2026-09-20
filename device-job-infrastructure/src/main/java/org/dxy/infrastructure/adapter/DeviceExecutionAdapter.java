package org.dxy.infrastructure.adapter;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.DrivePosition;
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
    public DeviceResult moveDisc(DiscPosition source, DrivePosition target, DiscId discId) {
        log.info("moveDisc: source={}, target={}, discId={}", source != null ? source.positionKey() : null, target != null ? target.driveIndex() : null, discId.value());
        return deviceOperator.placeDisc(discId, DriveId.builder().value((long) target.driveIndex()).build());
    }

    @Override
    public DeviceResult returnDisc(DrivePosition source, DiscPosition target, DiscId discId) {
        log.info("returnDisc: source={}, target={}, discId={}", source != null ? source.driveIndex() : null, target != null ? target.positionKey() : null, discId.value());
        return deviceOperator.returnDisc(discId, DriveId.builder().value((long) source.driveIndex()).build());
    }

    @Override
    public DeviceResult burn(DriveId driveId) {
        log.info("burn: driveId={}", driveId.value());
        return deviceOperator.startBurn(driveId);
    }

    @Override
    public DeviceResult scan(DriveId driveId) {
        log.info("scan: driveId={}", driveId.value());
        return deviceOperator.startScan(driveId);
    }

    @Override
    public DeviceResult migrate(DriveId driveId, DiscPosition target) {
        log.info("migrate: driveId={}, target={}", driveId.value(), target != null ? target.positionKey() : null);
        return deviceOperator.startMigrate(driveId, target);
    }
}
