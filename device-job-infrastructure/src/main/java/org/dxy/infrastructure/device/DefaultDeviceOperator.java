package org.dxy.infrastructure.device;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.dto.DeviceResult;
import org.dxy.type.dto.device.DeviceConfigSnapshot;
import org.dxy.type.dto.device.DeviceConnection;
import org.dxy.type.dto.device.DriveConfig;
import org.dxy.type.dto.device.MagazineConfig;
import org.dxy.type.dto.device.SlotConfig;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class DefaultDeviceOperator implements DeviceOperator {

    @Override
    public DeviceResult placeDisc(DiscId discId, DriveId driveId) {
        log.info("[device] place disc: discId={}, driveId={}", discId, driveId);
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult startBurn(DriveId driveId) {
        log.info("[device] start burn: driveId={}", driveId);
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult returnDisc(DiscId discId, DriveId driveId) {
        log.info("[device] return disc: discId={}, driveId={}", discId, driveId);
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult startScan(DriveId driveId) {
        log.info("[device] start scan: driveId={}", driveId);
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult startMigrate(DriveId driveId, DiscPosition target) {
        log.info("[device] start migrate: driveId={}, target={}", driveId, target != null ? target.positionKey() : null);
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

        List<DriveConfig> drives = new ArrayList<>(10);
        for (int i = 1; i <= 10; i++) {
            drives.add(DriveConfig.builder()
                    .resourceCode("DRIVE-" + i)
                    .index(i)
                    .status("IDLE")
                    .build());
        }

        List<MagazineConfig> magazines = new ArrayList<>(3);
        List<SlotConfig> slots = new ArrayList<>(30);
        for (int m = 1; m <= 3; m++) {
            String magCode = "MAGAZINE-" + m;
            magazines.add(MagazineConfig.builder()
                    .resourceCode(magCode)
                    .index(m)
                    .status("IDLE")
                    .build());

            for (int s = 1; s <= 10; s++) {
                int slotIndex = (m - 1) * 10 + s;
                String slotCode = "SLOT-" + slotIndex;
                SlotConfig.SlotConfigBuilder slotBuilder = SlotConfig.builder()
                        .resourceCode(slotCode)
                        .magazineCode(magCode)
                        .index(slotIndex);

                if (slotIndex % 3 == 1) {
                    slotBuilder.status("OCCUPIED").loadedDiscCode("DISC-" + slotIndex);
                } else {
                    slotBuilder.status("IDLE");
                }

                slots.add(slotBuilder.build());
            }
        }

        return DeviceConfigSnapshot.builder()
                .deviceCode(deviceCode)
                .deviceName(connection.getDeviceName())
                .drives(drives)
                .magazines(magazines)
                .slots(slots)
                .collectedAt(LocalDateTime.now())
                .build();
    }
}
