package org.dxy.domain.model.vo;

import lombok.Builder;

import java.util.List;
import java.util.Optional;

/**
 * 光驱位置值对象，描述设备中光驱的物理位置。
 * <p>
 * 光驱位于滚筒对面，从上往下依次排布。
 * 不是独立聚合根。
 */
@Builder
public record DrivePosition(int driveIndex) {

    public static Optional<DrivePosition> findByIndex(List<DrivePosition> positions, int driveIndex) {
        return positions.stream().filter(p -> p.driveIndex() == driveIndex).findFirst();
    }
}
