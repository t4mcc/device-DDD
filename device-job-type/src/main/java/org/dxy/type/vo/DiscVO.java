package org.dxy.type.vo;

import lombok.Builder;

/** 光盘状态视图 */
@Builder
public record DiscVO(
        Long discId,
        String discCode,
        String serialNumber,
        String model,
        Long capacityBytes,
        Long usableCapacityBytes,
        Long usedCapacity,
        String status,
        Boolean manuallyDisabled,
        String currentLocation,
        Long currentDriveId
) {
}
