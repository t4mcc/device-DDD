package org.dxy.cases.process.executor;

import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DriveId;
import org.springframework.stereotype.Component;

/**
 * 设备位置换算：把内部位置转换为设备协议位置。
 */
@Component
public class DevicePositionResolver {

    public String slotPosition(DiscPosition position) {
        if (position == null) {
            return null;
        }
        return "SLOT:" + position.column() + ":" + position.layer()
                + ":" + position.magazineSlot() + ":" + position.discSlot();
    }

    public String drivePosition(DriveId driveId) {
        return driveId == null ? null : "DRIVE:" + driveId.value();
    }
}
