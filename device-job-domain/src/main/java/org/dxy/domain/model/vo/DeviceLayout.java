package org.dxy.domain.model.vo;

import lombok.Builder;

/**
 * 设备空间几何定义（列 / 层 / 盘匣 / 每匣槽位数）。
 * 不是光盘占用状态，仅描述设备长什么样。
 */
@Builder
public record DeviceLayout(
        int columns,
        int layers,
        int magazines,
        int slotsPerMagazine
) {
    public static DeviceLayout standard() {
        return new DeviceLayout(6, 15, 5, 12);
    }
}
