package org.dxy.domain.port;

import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.type.constant.LocationType;
import org.dxy.type.dto.DeviceResult;

/**
 * 设备执行端口（领域层定义，基础设施层实现）。
 * 对应 PLC / 机械手控制器 / 光驱控制器等外部系统的硬件动作。
 */
public interface DeviceExecution {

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
