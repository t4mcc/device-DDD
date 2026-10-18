package org.dxy.domain.model.vo;

import org.dxy.domain.model.vo.id.DriveId;

/**
 * Z 轴标定：由设备型号配置决定层间距与光驱间距。
 * <p>取代原先散落在业务代码里的 {@code layer * 100} / {@code driveId * 100} 魔法数。</p>
 */
public record AxisCalibration(int layerSpacing, int magazineSpacing, int driveSpacing) {

    /** 标准标定：层间距 100、同层盘匣间距 10、光驱间距 100。 */
    public static AxisCalibration standard() {
        return new AxisCalibration(100, 10, 100);
    }

    /** 层对应的 Z 轴高度。 */
    public int zForLayer(int layer) {
        return layer * layerSpacing;
    }

    /** 层 + 盘匣对应的 Z 轴高度（同层盘匣垂直层叠）。 */
    public int zForSlot(int layer, int slot) {
        return layer * layerSpacing + (slot - 1) * magazineSpacing;
    }

    /** 光驱对应的 Z 轴高度。 */
    public int zForDrive(DriveId driveId) {
        return driveId == null ? 0 : driveId.value().intValue() * driveSpacing;
    }
}
