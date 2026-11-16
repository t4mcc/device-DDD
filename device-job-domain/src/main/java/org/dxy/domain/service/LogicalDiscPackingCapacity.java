package org.dxy.domain.service;

/** 逻辑盘装箱所需的纯容量快照，不持有 LogicalDisc 聚合。 */
public record LogicalDiscPackingCapacity(long usedBytes, long remainingBytes, long effectiveCapacityBytes) {

    public LogicalDiscPackingCapacity {
        if (usedBytes < 0 || remainingBytes < 0 || effectiveCapacityBytes <= 0) {
            throw new IllegalArgumentException("逻辑盘容量快照无效");
        }
        if (usedBytes > effectiveCapacityBytes || remainingBytes > effectiveCapacityBytes
                || usedBytes > Long.MAX_VALUE - remainingBytes
                || usedBytes + remainingBytes != effectiveCapacityBytes) {
            throw new IllegalArgumentException("逻辑盘容量快照不一致");
        }
    }

    public long finalUsedBytes(long additionalBytes) {
        if (additionalBytes < 0 || additionalBytes > remainingBytes) {
            throw new IllegalArgumentException("新增占用超出逻辑盘剩余容量");
        }
        return usedBytes + additionalBytes;
    }
}
