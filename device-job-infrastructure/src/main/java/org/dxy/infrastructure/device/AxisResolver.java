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

    public static int zFor(CarryTarget target) {
        if (target == null) {
            return 0;
        }
        if (target.isDrive()) {
            return target.driveId() == null ? 0 : target.driveId().value().intValue() * DRIVE_SPACING;
        }
        return target.position().layer() * LAYER_SPACING
                + (target.position().slot() - 1) * MAGAZINE_SPACING;
    }
}
