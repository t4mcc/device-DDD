package org.dxy.domain.service;

/** 装箱候选方案的评分事实；只包含当前文件和实际选中逻辑盘的数据。 */
public record LogicalDiscPackingCandidate(
        int participatingDiscCount,
        int newDiscCount,
        int crossDiscFileCount,
        long finalUsedBytes,
        long effectiveCapacityBytes,
        long recordingReadyExistingDiscCount,
        long recordingReadyDiscThresholdBytes
) {
    public LogicalDiscPackingCandidate {
        if (participatingDiscCount <= 0 || newDiscCount < 0 || crossDiscFileCount < 0 || finalUsedBytes < 0
                || effectiveCapacityBytes <= 0 || finalUsedBytes > effectiveCapacityBytes
                || newDiscCount > participatingDiscCount || recordingReadyExistingDiscCount < 0
                || recordingReadyDiscThresholdBytes < 0) {
            throw new IllegalArgumentException("装箱候选评分事实无效");
        }
    }

    public LogicalDiscPackingCandidate(int participatingDiscCount, int newDiscCount,
                                       int crossDiscFileCount, long finalUsedBytes,
                                       long effectiveCapacityBytes) {
        this(participatingDiscCount, newDiscCount, crossDiscFileCount, finalUsedBytes,
                effectiveCapacityBytes, 0, 0);
    }
}
