package org.dxy.infrastructure.device;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.type.constant.LocationType;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 桩实现：所有硬件动作直接返回 ok()。接入真实硬件 SDK/API 时替换。
 */
@Slf4j
@Component
public class DefaultDeviceOperator implements DeviceOperator {

    /** 桩：模拟 PLC 返回的型号；接真实硬件时改为向 PLC 读取 */
    private static final String DEFAULT_MODEL = "CDL-600";

    @Override
    public String readDeviceModel(String ip, Integer port) {
        log.info("[device] read model: ip={}, port={} -> {}", ip, port, DEFAULT_MODEL);
        return DEFAULT_MODEL;
    }

    @Override
    public DeviceResult rotateDrum(DeviceId deviceId, Integer column) {
        log.info("[device] rotate drum: deviceId={}, column={}", deviceId.value(), column);
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult openMagazine(MagazineId magazineId) {
        log.info("[device] open magazine: magazineId={}", magazineId.value());
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult closeMagazine(MagazineId magazineId) {
        log.info("[device] close magazine: magazineId={}", magazineId.value());
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult homeRobotArm(RobotId robotId) {
        log.info("[device] home robot arm: robotId={}", robotId.value());
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult clearRobotFault(RobotId robotId) {
        log.info("[device] clear robot fault: robotId={}", robotId.value());
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult clearDriveFault(DriveId driveId) {
        log.info("[device] clear drive fault: driveId={}", driveId.value());
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult pickDisc(RobotId robotId, DiscId discId, DiscPosition source) {
        log.info("[device] pick disc: robotId={}, discId={}, source={}", robotId.value(), discId.value(), source);
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult carryMove(RobotId robotId, Integer targetZ) {
        log.info("[device] carry move: robotId={}, targetZ={}", robotId.value(), targetZ);
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult placeDisc(RobotId robotId, DiscId discId, LocationType targetType, Long targetRef) {
        log.info("[device] place disc: robotId={}, discId={}, targetType={}, targetRef={}",
                robotId.value(), discId.value(), targetType, targetRef);
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult ejectTray(DriveId driveId) {
        log.info("[device] eject tray: driveId={}", driveId.value());
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult retractTray(DriveId driveId) {
        log.info("[device] retract tray: driveId={}", driveId.value());
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult startBurn(DriveId driveId) {
        log.info("[device] start burn: driveId={}", driveId.value());
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult startScan(DriveId driveId) {
        log.info("[device] start scan: driveId={}", driveId.value());
        return DeviceResult.ok();
    }

    @Override
    public DeviceResult startMigrate(DriveId driveId) {
        log.info("[device] start migrate: driveId={}", driveId.value());
        return DeviceResult.ok();
    }
}
