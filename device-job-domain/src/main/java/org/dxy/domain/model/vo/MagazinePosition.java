package org.dxy.domain.model.vo;

/**
 * 盘匣位置值对象：当前转筒列 + 层 + 层内盘匣位。
 * <p>列号为 1 基（与 {@link DiscPosition}、盘匣台账和 {@code Drum.currentColumn} 一致）。</p>
 */
public record MagazinePosition(int column, int layer, int magazineSlot) {

    public MagazinePosition {
        if (column < 1) {
            throw new IllegalArgumentException("列号必须从 1 开始: " + column);
        }
        if (layer < 1) {
            throw new IllegalArgumentException("层号必须从 1 开始: " + layer);
        }
        if (magazineSlot < 1) {
            throw new IllegalArgumentException("盘匣位必须从 1 开始: " + magazineSlot);
        }
    }
}
