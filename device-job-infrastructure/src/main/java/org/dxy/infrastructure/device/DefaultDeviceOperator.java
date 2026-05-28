package org.dxy.infrastructure.device;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.dto.DeviceResult;
import org.dxy.type.dto.device.DeviceConfigSnapshot;
import org.dxy.type.dto.device.DeviceConnection;
import org.dxy.type.dto.device.DriveConfig;
import org.dxy.type.dto.device.MagazineConfig;
import org.dxy.type.dto.device.RobotConfig;
import org.dxy.type.dto.device.SlotConfig;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
public class DefaultDeviceOperator implements DeviceOperator {

    @Override
    public DeviceResult placeDisc(DiscId discId, DriveId driveId) {
        log.info("[device] place disc: discId={}, driveId={}", discId, driveId);
        // TODO: call real device SDK/API.
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult startBurn(DriveId driveId) {
        log.info("[device] start burn: driveId={}", driveId);
        // TODO: call real device SDK/API.
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult returnDisc(DiscId discId, DriveId driveId) {
        log.info("[device] return disc: discId={}, driveId={}", discId, driveId);
        // TODO: call real device SDK/API.
        return DeviceResult.ok();
    }

    @Override
    public DeviceConfigSnapshot getDeviceConfig(DeviceConnection connection) {
        log.info("[device] read config: deviceCode={}, host={}, port={}",
                connection.getDeviceCode(), connection.getHost(), connection.getPort());

        String deviceCode = connection.getDeviceCode();
        if (deviceCode == null || deviceCode.isBlank()) {
            deviceCode = connection.getHost() + ":" + connection.getPort();
        }

        return DeviceConfigSnapshot.builder()
                .deviceCode(deviceCode)
                .deviceName(connection.getDeviceName())
                .drives(List.of(
                        DriveConfig.builder().resourceCode("DRIVE-1").index(1).status("IDLE").build(),
                        DriveConfig.builder().resourceCode("DRIVE-2").index(2).status("IDLE").build()
                ))
                .magazines(List.of(
                        MagazineConfig.builder().resourceCode("MAGAZINE-1").index(1).status("IDLE").build()
                ))
                .slots(List.of(
                        SlotConfig.builder().resourceCode("SLOT-1").magazineCode("MAGAZINE-1").index(1).status("OCCUPIED").loadedDiscCode("DISC-1").build(),
                        SlotConfig.builder().resourceCode("SLOT-2").magazineCode("MAGAZINE-1").index(2).status("IDLE").build(),
                        SlotConfig.builder().resourceCode("SLOT-3").magazineCode("MAGAZINE-1").index(3).status("IDLE").build()
                ))
                .robots(List.of(
                        RobotConfig.builder().resourceCode("ROBOT-1").index(1).status("IDLE").build()
                ))
                .collectedAt(LocalDateTime.now())
                .build();
    }
}
