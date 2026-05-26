package org.dxy.infrastructure.device;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.dto.DeviceResult;

public interface DeviceOperator {

    DeviceResult placeDisc(DiscId discId, DriveId driveId);

    DeviceResult startBurn(DriveId driveId);

    DeviceResult returnDisc(DiscId discId, DriveId driveId);
}
