package org.dxy.type.vo;

import lombok.Builder;

/**
 * 光盘型号目录项。
 *
 * @param model               型号编码
 * @param capacityPerSide     单面标称容量（字节）
 * @param usableCapacityPerSide 单面实际可写容量（字节）
 * @param sideCount           盘面数量：1 或 2
 */
@Builder
public record DiscModelVO(
        String model,
        long capacityPerSide,
        long usableCapacityPerSide,
        int sideCount
) {
}
