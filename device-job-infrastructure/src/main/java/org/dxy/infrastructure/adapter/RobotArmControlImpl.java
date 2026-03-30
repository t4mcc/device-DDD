package org.dxy.infrastructure.adapter;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.RobotArmControl;
import org.dxy.type.constant.RobotArmStatus;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/25 22:45
 */
@Component
public class RobotArmControlImpl implements RobotArmControl {

    @Override
    public DeviceResult pickDiscFromStorage(DiscId discId) {
        return null;
    }

    @Override
    public DeviceResult placeDiscToDrive(DiscId discId, DriveId driveId) {
        return null;
    }

    @Override
    public DeviceResult returnDiscToStorage(DiscId discId) {
        return null;
    }

    @Override
    public RobotArmStatus getStatus() {
        return null;
    }

    @Override
    public DeviceResult returnDisc(DiscId discId, DriveId driveId) {
        return null;
    }
}
