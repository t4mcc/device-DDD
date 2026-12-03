package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.entity.RobotArm;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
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
                po.getRobotStatus() != null ? RobotStatus.valueOf(po.getRobotStatus()) : RobotStatus.IDLE);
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
}
