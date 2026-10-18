package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.vo.DeviceLayout;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.DeviceStatus;
import org.dxy.type.constant.DrumStatus;
import org.dxy.type.po.DevicePO;
import org.springframework.stereotype.Component;

/**
 * 转换器：Device 聚合 ↔ DevicePO
 */
@Component
public class DeviceConverter {

    public DevicePO toPO(Device device) {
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
                .columns(device.getLayout() != null ? device.getLayout().columns() : null)
                .layers(device.getLayout() != null ? device.getLayout().layers() : null)
                .magazines(device.getLayout() != null ? device.getLayout().magazines() : null)
                .slotsPerMagazine(device.getLayout() != null ? device.getLayout().slotsPerMagazine() : null)
                .drives(device.getLayout() != null ? device.getLayout().drives() : null)
                .build();
    }

    public Device toDomain(DevicePO po) {
        if (po == null) {
            return null;
        }
        DeviceLayout layout = DeviceLayout.builder()
                .columns(po.getColumns() != null ? po.getColumns() : 6)
                .layers(po.getLayers() != null ? po.getLayers() : 15)
                .magazines(po.getMagazines() != null ? po.getMagazines() : 5)
                .slotsPerMagazine(po.getSlotsPerMagazine() != null ? po.getSlotsPerMagazine() : 12)
                .drives(po.getDrives() != null ? po.getDrives() : 4)
                .build();
        Drum drum = Drum.restore(
                layout.columns(),
                layout.layers(),
                layout.magazines(),
                layout.slotsPerMagazine(),
                po.getDrumStatus() != null ? DrumStatus.valueOf(po.getDrumStatus()) : DrumStatus.LOCKED,
                po.getCurrentColumn());
        DeviceModel model = po.getModel() != null
                ? DeviceModel.fromCode(po.getModel())
                : DeviceModel.CDL_600;
        return Device.load(
                DeviceId.builder().value(po.getId()).build(),
                po.getIp(),
                po.getPort(),
                model,
                po.getStatus() != null ? DeviceStatus.valueOf(po.getStatus()) : DeviceStatus.ONLINE,
                po.getActivated() != null && po.getActivated(),
                po.getLockOwnerTaskId() != null ? TaskId.builder().value(po.getLockOwnerTaskId()).build() : null,
                layout,
                drum
        );
    }
}
