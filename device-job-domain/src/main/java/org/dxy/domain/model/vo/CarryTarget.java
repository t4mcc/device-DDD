package org.dxy.domain.model.vo;

import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * 搬运目标（业务语义）：槽位或光驱。
 * <p>不含硬件 Z 坐标；Z 由设备型号标定在领域内解析。</p>
 */
public record CarryTarget(DeviceId deviceId, DiscPosition position, DriveId driveId) {

    public static CarryTarget toSlot(DeviceId deviceId, DiscPosition position) {
        return new CarryTarget(deviceId, position, null);
    }

    /** 手动移动场景：由层、盘匣号确定目标。 */
    public static CarryTarget toSlot(DeviceId deviceId, int layer, int slot) {
        return new CarryTarget(deviceId,
                DiscPosition.builder().column(0).layer(layer).slot(slot).discIndex(0).build(), null);
    }

    public static CarryTarget toDrive(DeviceId deviceId, DriveId driveId) {
        return new CarryTarget(deviceId, null, driveId);
    }

    /** 归位目标（Z=0）。 */
    public static CarryTarget home() {
        return new CarryTarget(null,
                DiscPosition.builder().column(0).layer(0).slot(1).discIndex(0).build(), null);
    }

    public boolean isDrive() {
        return driveId != null;
    }
}
