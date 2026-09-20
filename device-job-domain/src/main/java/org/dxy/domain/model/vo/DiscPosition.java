package org.dxy.domain.model.vo;

import lombok.Builder;

import java.util.List;
import java.util.Optional;

/**
 * 光盘位置值对象，描述设备中光盘的物理位置。
 * <p>
 * 层级：column（列 1-6）→ layer（层 1-15）→ slot（盘匣 1-5）→ discIndex（盘匣内光盘位 1-12）。
 * 不是独立聚合根。
 */
@Builder
public record DiscPosition(int column, int layer, int slot, int discIndex) {

    public String positionKey() {
        return column + "-" + layer + "-" + slot + "-" + discIndex;
    }

    public static Optional<DiscPosition> findByCoordinate(List<DiscPosition> positions, int column, int layer, int slot, int discIndex) {
        return positions.stream()
                .filter(p -> p.column() == column && p.layer() == layer
                        && p.slot() == slot && p.discIndex() == discIndex)
                .findFirst();
    }

    public static List<DiscPosition> filterByColumn(List<DiscPosition> positions, int column) {
        return positions.stream().filter(p -> p.column() == column).toList();
    }

    public static List<DiscPosition> filterByLayer(List<DiscPosition> positions, int layer) {
        return positions.stream().filter(p -> p.layer() == layer).toList();
    }

    public static List<DiscPosition> filterBySlot(List<DiscPosition> positions, int slot) {
        return positions.stream().filter(p -> p.slot() == slot).toList();
    }
}
