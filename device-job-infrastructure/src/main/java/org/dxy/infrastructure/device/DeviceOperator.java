package org.dxy.infrastructure.device;

import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.DiscScanResult;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.domain.model.vo.DeviceResult;

/**
 * 硬件抽象（PLC / 机械手 / 光驱控制器）。DefaultDeviceOperator 为桩实现。
 * <p>所有动作同步返回 {@link DeviceResult}：调用方据 success 决定后续。</p>
 */
public interface DeviceOperator {

    /**
     * 读取设备型号：PLC 内部已记录本机型号，注册时读取回来。
     * <p>返回空表示通信失败或 PLC 未记录型号。</p>
     */
    String readDeviceModel(String ip, Integer port);

    DeviceResult rotateDrum(DeviceId deviceId, Integer column);

    DeviceResult openMagazine(MagazineId magazineId);

    DeviceResult closeMagazine(MagazineId magazineId);

    DeviceResult initializeSlot(MagazineId magazineId, int slotIndex);

    DeviceResult pickDisc(DeviceId deviceId, DiscId discId, DiscPosition source);

    DeviceResult carryMove(DeviceId deviceId, Integer targetZ);

    DeviceResult placeDisc(DeviceId deviceId, DiscId discId, LocationType targetType, Long targetRef);

    DeviceResult ejectTray(DriveId driveId);

    DeviceResult retractTray(DriveId driveId);

    DeviceResult homeRobotArm(DeviceId deviceId);

    DeviceResult clearRobotFault(DeviceId deviceId);

    DeviceResult clearDriveFault(DriveId driveId);

    DeviceResult startBurn(DriveId driveId);

    DiscScanResult startScan(DriveId driveId);

    DeviceResult startMigrate(DriveId driveId);
}
