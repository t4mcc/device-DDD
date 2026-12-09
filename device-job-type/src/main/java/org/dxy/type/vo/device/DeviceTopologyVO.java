package org.dxy.type.vo.device;

import lombok.Builder;

/**
 * 设备型号拓扑参数。
 *
 * @param columns           列数
 * @param layers            每列层数
 * @param magazinesPerLayer 每层盘匣数
 * @param slotsPerMagazine  每个盘匣的槽位数
 */
@Builder
public record DeviceTopologyVO(
        int columns,
        int layers,
        int magazinesPerLayer,
        int slotsPerMagazine
) {
}
