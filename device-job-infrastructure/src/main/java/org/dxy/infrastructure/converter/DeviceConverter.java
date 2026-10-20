package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.entity.RobotArm;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.DeviceStatus;
import org.dxy.type.constant.DrumStatus;
import org.dxy.type.constant.RobotStatus;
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
                .lockOwnerTaskId(device.getLockOwnerTaskId() != null ? device.getLockOwnerTaskId().value() : null)
                .columns(device.getDrum() != null ? device.getDrum().getColumns() : null)
                .layers(device.getDrum() != null ? device.getDrum().getLayers() : null)
                .magazines(device.getDrum() != null ? device.getDrum().getMagazinesPerLayer() : null)
                .slotsPerMagazine(device.getDrum() != null ? device.getDrum().getSlotsPerMagazine() : null)
                .drives(device.getModel() != null ? device.getModel().getDrives() : null)
                .robotStatus(robot != null && robot.getStatus() != null ? robot.getStatus().name() : null)
                .robotCarryingDiscId(robot != null && robot.getCarryingDiscId() != null
                        ? robot.getCarryingDiscId().value() : null)
                .robotTargetType(target == null ? null : (target.isDrive() ? "DRIVE" : "SLOT"))
                .robotTargetDriveId(target != null && target.isDrive() ? target.driveId().value() : null)
                .robotTargetColumn(target != null && !target.isDrive() ? target.position().column() : null)
                .robotTargetLayer(target != null && !target.isDrive() ? target.position().layer() : null)
                .robotTargetSlot(target != null && !target.isDrive() ? target.position().slot() : null)
                .robotTargetDiscIndex(target != null && !target.isDrive() ? target.position().discIndex() : null)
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
                po.getLockOwnerTaskId() != null ? TaskId.builder().value(po.getLockOwnerTaskId()).build() : null,
                drum,
                robot
        );
    }

    private CarryTarget toTarget(DevicePO po) {
        if ("DRIVE".equals(po.getRobotTargetType()) && po.getRobotTargetDriveId() != null) {
            return CarryTarget.toDrive(null, DriveId.builder().value(po.getRobotTargetDriveId()).build());
        }
        if ("SLOT".equals(po.getRobotTargetType()) && po.getRobotTargetColumn() != null) {
            return CarryTarget.toSlot(null, DiscPosition.builder()
                    .column(po.getRobotTargetColumn())
                    .layer(po.getRobotTargetLayer())
                    .slot(po.getRobotTargetSlot())
                    .discIndex(po.getRobotTargetDiscIndex())
                    .build());
        }
        return null;
    }
}
