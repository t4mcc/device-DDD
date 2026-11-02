package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.entity.RobotArm;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.MagazinePosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.DeviceStatus;
import org.dxy.domain.model.vo.DrumStatus;
import org.dxy.domain.model.vo.RobotStatus;
import org.dxy.type.po.DevicePO;
import org.springframework.stereotype.Component;

/**
 * 转换器：Device 聚合 ↔ DevicePO
 */
@Component
public class DeviceConverter {

    public DevicePO toPO(Device device) {
        RobotArm robot = device.getRobot();
        CarryTarget target = robot != null ? robot.getCurrentTarget() : null;
        String targetType = null;
        Long targetDriveId = null;
        Integer targetColumn = null;
        Integer targetLayer = null;
        Integer targetSlot = null;
        Integer targetDiscIndex = null;
        if (target instanceof CarryTarget.DriveTarget drive) {
            targetType = "DRIVE";
            targetDriveId = drive.driveId().value();
        } else if (target instanceof CarryTarget.SlotTarget slot) {
            targetType = "SLOT";
            targetColumn = slot.position().column();
            targetLayer = slot.position().layer();
            targetSlot = slot.position().magazineSlot();
            targetDiscIndex = slot.position().discSlot();
        } else if (target instanceof CarryTarget.MagazineTarget magazine) {
            targetType = "MAGAZINE";
            targetColumn = magazine.position().column();
            targetLayer = magazine.position().layer();
            targetSlot = magazine.position().magazineSlot();
        } else if (target instanceof CarryTarget.HomeTarget) {
            targetType = "HOME";
        }
        return DevicePO.builder()
                .id(device.getDeviceId().value())
                .ip(device.getIp())
                .port(device.getPort())
                .model(device.getModel() != null ? device.getModel().getCode() : null)
                .status(device.getStatus() != null ? device.getStatus().name() : null)
                .activated(device.isActivated())
                .drumStatus(device.getDrum() != null && device.getDrum().getStatus() != null
                        ? device.getDrum().getStatus().name() : null)
                .currentColumn(device.getDrum() != null ? device.getDrum().getCurrentColumn() : null)
                .columns(device.getDrum() != null ? device.getDrum().getColumns() : null)
                .layers(device.getDrum() != null ? device.getDrum().getLayers() : null)
                .magazines(device.getDrum() != null ? device.getDrum().getMagazinesPerLayer() : null)
                .slotsPerMagazine(device.getDrum() != null ? device.getDrum().getSlotsPerMagazine() : null)
                .drives(device.getModel() != null ? device.getModel().getDrives() : null)
                .robotStatus(robot != null && robot.getStatus() != null ? robot.getStatus().name() : null)
                .robotCarryingDiscId(robot != null && robot.getCarryingDiscId() != null
                        ? robot.getCarryingDiscId().value() : null)
                .robotTargetType(targetType)
                .robotTargetDriveId(targetDriveId)
                .robotTargetColumn(targetColumn)
                .robotTargetLayer(targetLayer)
                .robotTargetSlot(targetSlot)
                .robotTargetDiscIndex(targetDiscIndex)
                .build();
    }

    public Device toDomain(DevicePO po) {
        if (po == null) {
            return null;
        }
        Drum drum = Drum.restore(
                po.getColumns() != null ? po.getColumns() : 6,
                po.getLayers() != null ? po.getLayers() : 15,
                po.getMagazines() != null ? po.getMagazines() : 5,
                po.getSlotsPerMagazine() != null ? po.getSlotsPerMagazine() : 12,
                po.getDrumStatus() != null ? DrumStatus.valueOf(po.getDrumStatus()) : DrumStatus.LOCKED,
                po.getCurrentColumn());
        DeviceModel model = po.getModel() != null
                ? DeviceModel.fromCode(po.getModel())
                : DeviceModel.CDL_600;
        RobotArm robot = RobotArm.load(
                po.getRobotStatus() != null ? RobotStatus.valueOf(po.getRobotStatus()) : RobotStatus.IDLE,
                po.getRobotCarryingDiscId() != null ? DiscId.builder().value(po.getRobotCarryingDiscId()).build() : null,
                toTarget(po));
        return Device.load(
                DeviceId.builder().value(po.getId()).build(),
                po.getIp(),
                po.getPort(),
                model,
                po.getStatus() != null ? DeviceStatus.valueOf(po.getStatus()) : DeviceStatus.ONLINE,
                po.getActivated() != null && po.getActivated(),
                drum,
                robot
        );
    }

    private CarryTarget toTarget(DevicePO po) {
        String type = po.getRobotTargetType();
        if ("DRIVE".equals(type) && po.getRobotTargetDriveId() != null) {
            return CarryTarget.toDrive(DriveId.builder().value(po.getRobotTargetDriveId()).build());
        }
        if ("HOME".equals(type)) {
            return CarryTarget.home();
        }
        if ("SLOT".equals(type)
                && isPositive(po.getRobotTargetColumn())
                && isPositive(po.getRobotTargetLayer())
                && isPositive(po.getRobotTargetSlot())
                && isPositive(po.getRobotTargetDiscIndex())) {
            return CarryTarget.toSlot(new DiscPosition(
                    po.getRobotTargetColumn(), po.getRobotTargetLayer(),
                    po.getRobotTargetSlot(), po.getRobotTargetDiscIndex()));
        }
        if (("SLOT".equals(type) || "MAGAZINE".equals(type))
                && isPositive(po.getRobotTargetLayer())
                && isPositive(po.getRobotTargetSlot())) {
            int column = isPositive(po.getRobotTargetColumn()) ? po.getRobotTargetColumn() : 1;
            return CarryTarget.toMagazine(new MagazinePosition(
                    column, po.getRobotTargetLayer(), po.getRobotTargetSlot()));
        }
        return null;
    }

    private boolean isPositive(Integer value) {
        return value != null && value > 0;
    }
}
