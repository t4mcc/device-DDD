package org.dxy.domain.service;

/** 小文件快速分配与大文件评分求解之间的容量阈值。 */
public record LogicalDiscAllocationThreshold(long bytes) {

    public static final long DEFAULT_BYTES = 1024L * 1024 * 1024;

    public LogicalDiscAllocationThreshold {
        if (bytes <= 0) {
            throw new IllegalArgumentException("小文件分配阈值必须大于0");
        }
    }

    public static LogicalDiscAllocationThreshold defaults() {
        return new LogicalDiscAllocationThreshold(DEFAULT_BYTES);
    }
}
