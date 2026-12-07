package org.dxy.type.vo;

import lombok.Builder;

import java.util.List;

/** 光盘状态视图：物理光盘 + 当前朝上盘面 + 全部盘面。 */
@Builder
public record DiscVO(
        Long discId,
        String discCode,
        String serialNumber,
        String model,
        String faceUpSide,
        List<DiscSideVO> sides,
        /** 兼容字段：当前朝上盘面的标称容量。 */
        Long capacityBytes,
        /** 兼容字段：当前朝上盘面的实际可写容量。 */
        Long usableCapacityBytes,
        /** 兼容字段：当前朝上盘面的已用容量。 */
        Long usedCapacity,
        /** 兼容字段：当前朝上盘面的状态。 */
        String status,
        /** 兼容字段：当前朝上盘面的禁用状态。 */
        Boolean disabled,
        String currentLocation,
        Long currentDriveId
) {
}
