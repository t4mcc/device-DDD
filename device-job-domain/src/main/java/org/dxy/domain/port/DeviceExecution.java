package org.dxy.domain.port;

import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.DiscScanResult;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.domain.model.vo.DeviceResult;

/**
 * 设备执行端口（领域层定义，基础设施层实现）。
 * 对应 PLC / 机械手控制器 / 光驱控制器等外部系统的硬件动作。
 * <p>机械手由设备 {@link DeviceId} 标识（一设备一机械手）。
 * 手动控制类动作（转筒/盘匣/抽片/归位/清障）为同步调用：
 * 实现方返回 {@link DeviceResult}，用例据其结果决定是否落库与推送。</p>
 */
public interface DeviceExecution {

    /**
     * 读取设备型号（PLC 内部记录的型号）。
     * <p>注册流程第一步调用；返回空表示 PLC 未返回型号或通信失败。</p>
     */
    String readDeviceModel(String ip, Integer port);

    DeviceResult rotateDrum(DeviceId deviceId, Integer column);

    DeviceResult openMagazine(MagazineId magazineId);

    DeviceResult closeMagazine(MagazineId magazineId);

    DeviceResult pickDisc(DeviceId deviceId, DiscId discId, DiscPosition source);

    DeviceResult carryMove(DeviceId deviceId, CarryTarget target);

    DeviceResult placeDisc(DeviceId deviceId, DiscId discId, LocationType targetType, Long targetRef);

    DeviceResult ejectTray(DriveId driveId);

    DeviceResult retractTray(DriveId driveId);

    DeviceResult homeRobotArm(DeviceId deviceId);

    DeviceResult clearRobotFault(DeviceId deviceId);

    DeviceResult clearDriveFault(DriveId driveId);

    DeviceResult startBurn(DriveId driveId);

    /**
     * 带逻辑盘清单的刻录入口；未实现清单能力的适配器可沿用旧刻录行为。
     */
    default DeviceResult startBurn(DriveId driveId, LogicalDiscId logicalDiscId) {
        return startBurn(driveId);
    }

    DiscScanResult startScan(DriveId driveId);

    DeviceResult startMigrate(DriveId driveId);
}
