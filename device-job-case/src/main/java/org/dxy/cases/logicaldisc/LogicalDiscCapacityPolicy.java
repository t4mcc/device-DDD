package org.dxy.cases.logicaldisc;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 逻辑盘容量策略：逻辑容量默认取物理容量的 80%，预留坏块和刻录开销。
 */
@Component
public class LogicalDiscCapacityPolicy {

    private final long physicalCapacityBytes;
    private final double usableRatio;
    private final long capacityBytes;

    public LogicalDiscCapacityPolicy(
            @Value("${device-job.logical-disc.physical-capacity-bytes:107374182400}") long physicalCapacityBytes,
            @Value("${device-job.logical-disc.usable-ratio:0.8}") double usableRatio) {
        if (physicalCapacityBytes <= 0) {
            throw new IllegalArgumentException("物理光盘容量必须大于0");
        }
        if (usableRatio <= 0 || usableRatio > 1) {
            throw new IllegalArgumentException("逻辑盘可用比例必须在 0 到 1 之间");
        }
        this.physicalCapacityBytes = physicalCapacityBytes;
        this.usableRatio = usableRatio;
        this.capacityBytes = (long) Math.floor(physicalCapacityBytes * usableRatio);
        if (this.capacityBytes <= 0) {
            throw new IllegalArgumentException("计算出的逻辑盘容量必须大于0");
        }
    }

    public long capacityBytes() {
        return capacityBytes;
    }

    public long physicalCapacityBytes() {
        return physicalCapacityBytes;
    }

    public double usableRatio() {
        return usableRatio;
    }
}
