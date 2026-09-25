package org.dxy.domain.model.vo;

import lombok.Builder;

/**
 * 设备空间几何定义（列 / 层 / 盘匣 / 每匣槽位数 / 光驱数）。
 * <p>由设备型号决定：PLC 上报型号 → 型号对应默认配置。
 * 不是光盘占用状态，仅描述设备长什么样。</p>
 */
@Builder
public record DeviceLayout(
        /** 列数（转筒圆周均分的列，列号 0 基） */
        int columns,
        /** 层数（垂直方向层号 1 基） */
        int layers,
        /** 每层盘匣数 */
        int magazines,
        /** 每个盘匣的槽位数（可放盘片数） */
        int slotsPerMagazine,
        /** 光驱数量 */
        int drives
) {
    /** 默认型号配置：6 列 × 15 层 × 5 盘匣 × 12 盘、4 光驱 */
    public static DeviceLayout standard() {
        return new DeviceLayout(6, 15, 5, 12, 4);
    }
}
