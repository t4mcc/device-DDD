package org.dxy.infrastructure.device;

import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.dto.DeviceResult;
import org.dxy.type.dto.device.DeviceConfigSnapshot;
import org.dxy.type.dto.device.DeviceConnection;

public interface DeviceOperator {

    DeviceResult placeDisc(DiscId discId, DriveId driveId);

    DeviceResult startBurn(DriveId driveId);

    DeviceResult returnDisc(DiscId discId, DriveId driveId);

    DeviceResult startScan(DriveId driveId);

    DeviceResult startMigrate(DriveId driveId, DiscPosition target);

    DeviceConfigSnapshot getDeviceConfig(DeviceConnection connection);
}
