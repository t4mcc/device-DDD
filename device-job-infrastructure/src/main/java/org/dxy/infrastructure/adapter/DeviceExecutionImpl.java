package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.infrastructure.device.AxisResolver;
import org.dxy.infrastructure.device.DeviceOperator;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.type.po.DrivePO;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.domain.model.vo.DiscScanResult;
import org.springframework.stereotype.Component;

/**
 * 适配器：DeviceExecution 端口 → DeviceOperator 硬件实现
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceExecutionImpl implements DeviceExecution {

    private final DeviceOperator deviceOperator;
    private final DriveService driveService;

    @Override
    public String readDeviceModel(String ip, Integer port) {
        return deviceOperator.readDeviceModel(ip, port);
    }

    @Override
    public DeviceResult rotateDrum(DeviceId deviceId, Integer column) {
        return deviceOperator.rotateDrum(deviceId, column);
    }

    @Override
    public DeviceResult openMagazine(MagazineId magazineId) {
        return deviceOperator.openMagazine(magazineId);
    }

    @Override
    public DeviceResult closeMagazine(MagazineId magazineId) {
        return deviceOperator.closeMagazine(magazineId);
    }

    @Override
    public DeviceResult initializeSlot(MagazineId magazineId, int slotIndex) {
        return deviceOperator.initializeSlot(magazineId, slotIndex);
    }

    @Override
    public DeviceResult homeRobotArm(DeviceId deviceId) {
        return deviceOperator.homeRobotArm(deviceId);
    }

    @Override
    public DeviceResult clearRobotFault(DeviceId deviceId) {
        return deviceOperator.clearRobotFault(deviceId);
    }

    @Override
    public DeviceResult clearDriveFault(DriveId driveId) {
        return deviceOperator.clearDriveFault(driveId);
    }

    @Override
    public DeviceResult pickDisc(DeviceId deviceId, DiscId discId, DiscPosition source) {
        return deviceOperator.pickDisc(deviceId, discId, source);
    }

    @Override
    public DeviceResult carryMove(DeviceId deviceId, CarryTarget target) {
        int targetZ = target instanceof CarryTarget.DriveTarget drive
                ? AxisResolver.zForDriveIndex(driveIndex(deviceId, drive.driveId()))
                : AxisResolver.zFor(target);
        return deviceOperator.carryMove(deviceId, targetZ);
    }

    private int driveIndex(DeviceId deviceId, DriveId driveId) {
        LambdaQueryWrapper<DrivePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DrivePO::getDeviceId, deviceId.value()).orderByAsc(DrivePO::getId);
        var drives = driveService.list(wrapper);
        for (int i = 0; i < drives.size(); i++) {
            if (driveId.value().equals(drives.get(i).getId())) {
                return i;
            }
        }
        return 0;
    }

    @Override
    public DeviceResult placeDisc(DeviceId deviceId, DiscId discId, LocationType targetType, Long targetRef) {
        return deviceOperator.placeDisc(deviceId, discId, targetType, targetRef);
    }

    @Override
    public DeviceResult ejectTray(DriveId driveId) {
        return deviceOperator.ejectTray(driveId);
    }

    @Override
    public DeviceResult retractTray(DriveId driveId) {
        return deviceOperator.retractTray(driveId);
    }

    @Override
    public DeviceResult startBurn(DriveId driveId) {
        return deviceOperator.startBurn(driveId);
    }

    @Override
    public DiscScanResult startScan(DriveId driveId) {
        return deviceOperator.startScan(driveId);
    }

    @Override
    public DeviceResult startMigrate(DriveId driveId) {
        return deviceOperator.startMigrate(driveId);
    }
}
