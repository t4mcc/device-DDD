package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.DriveStatus;
import org.dxy.type.constant.TrayState;
import org.dxy.type.po.DrivePO;
import org.springframework.stereotype.Component;

/**
 * 转换器：Drive 聚合 ↔ DrivePO
 */
@Component
public class DriveConverter {

    public DrivePO toPO(Drive drive) {
        return DrivePO.builder()
                .id(drive.getDriveId().value())
                .deviceId(drive.getDeviceId() != null ? drive.getDeviceId().value() : null)
                .status(drive.getStatus() != null ? drive.getStatus().name() : null)
                .currentDiscId(drive.getCurrentDiscId() != null ? drive.getCurrentDiscId().value() : null)
                .trayState(drive.getTrayState() != null ? drive.getTrayState().name() : null)
                .build();
    }

    public Drive toDomain(DrivePO po) {
        if (po == null) {
            return null;
        }
        return Drive.load(
                DriveId.builder().value(po.getId()).build(),
                po.getDeviceId() != null ? DeviceId.builder().value(po.getDeviceId()).build() : null,
                po.getStatus() != null ? DriveStatus.valueOf(po.getStatus()) : DriveStatus.IDLE,
                po.getCurrentDiscId() != null ? DiscId.builder().value(po.getCurrentDiscId()).build() : null,
                po.getTrayState() != null ? TrayState.valueOf(po.getTrayState()) : TrayState.RETRACTED
        );
    }
}
