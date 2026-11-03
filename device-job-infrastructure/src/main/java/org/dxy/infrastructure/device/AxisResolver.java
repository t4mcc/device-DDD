package org.dxy.infrastructure.device;

import org.dxy.domain.model.vo.CarryTarget;

/**
 * Z 轴解析（基础设施层）：把业务搬运目标换算为机械手 Z 高度。
 * <p>Z 只存在于基础设施/硬件层，领域与应用层不感知。</p>
 */
public final class AxisResolver {

    private static final int LAYER_SPACING = 100;
    private static final int MAGAZINE_SPACING = 10;
    private static final int DRIVE_SPACING = 100;

    private AxisResolver() {
    }

    /** 按光驱在当前设备内的顺序索引解析 Z 高度。 */
    public static int zForDriveIndex(int driveIndex) {
        return Math.max(driveIndex, 0) * DRIVE_SPACING;
    }

    public static int zFor(CarryTarget target) {
        if (target instanceof CarryTarget.DriveTarget drive) {
            return drive.driveId().value().intValue() * DRIVE_SPACING;
        }
        if (target instanceof CarryTarget.SlotTarget slot) {
            return zFor(slot.position().layer(), slot.position().magazineSlot());
        }
        if (target instanceof CarryTarget.MagazineTarget magazine) {
            return zFor(magazine.position().layer(), magazine.position().magazineSlot());
        }
        return 0;
    }

    private static int zFor(int layer, int slot) {
        return layer * LAYER_SPACING + (slot - 1) * MAGAZINE_SPACING;
    }
}
