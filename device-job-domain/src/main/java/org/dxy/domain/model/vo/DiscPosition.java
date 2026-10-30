package org.dxy.domain.model.vo;

/**
 * 光盘位置值对象，描述设备中光盘的物理位置。
 * <p>
 * 层级：column（列）→ layer（层）→ magazineSlot（层内盘匣）→ discSlot（盘匣内光盘槽位）。
 * 各维度均为 1 基，只校验下限；上限由设备转筒几何（{@code Drum}）负责。
 * 不是独立聚合根。
 */
public record DiscPosition(int column, int layer, int magazineSlot, int discSlot) {

    public DiscPosition {
        if (column < 1) {
            throw new IllegalArgumentException("列号必须从 1 开始: " + column);
        }
        if (layer < 1) {
            throw new IllegalArgumentException("层号必须从 1 开始: " + layer);
        }
        if (magazineSlot < 1) {
            throw new IllegalArgumentException("盘匣位必须从 1 开始: " + magazineSlot);
        }
        if (discSlot < 1) {
            throw new IllegalArgumentException("光盘槽位必须从 1 开始: " + discSlot);
        }
    }
}
