package org.dxy.infrastructure.device;

import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.type.constant.LocationType;
import org.dxy.type.dto.DeviceResult;

/**
 * 硬件抽象（PLC / 机械手 / 光驱控制器）。DefaultDeviceOperator 为桩实现。
 */
public interface DeviceOperator {

    DeviceResult rotateDrum(DeviceId deviceId, Integer column);

    DeviceResult pickDisc(RobotId robotId, DiscId discId, DiscPosition source);

    DeviceResult carryMove(RobotId robotId, Integer targetZ);

    DeviceResult placeDisc(RobotId robotId, DiscId discId, LocationType targetType, Long targetRef);

    DeviceResult ejectTray(DriveId driveId);

    DeviceResult retractTray(DriveId driveId);

    DeviceResult startBurn(DriveId driveId);

    DeviceResult startScan(DriveId driveId);

    DeviceResult startMigrate(DriveId driveId);
}
