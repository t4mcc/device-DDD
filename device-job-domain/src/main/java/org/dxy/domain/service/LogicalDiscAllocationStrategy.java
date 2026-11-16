package org.dxy.domain.service;

import java.util.List;

/** 根据对齐后的块容量选择单盘快速路径、贪心分配或加权求解。 */
public interface LogicalDiscAllocationStrategy {

    LogicalDiscPackingPlan allocate(List<Long> blockSizes,
                                    List<LogicalDiscPackingCapacity> existingDiscs,
                                    long newDiscCapacityBytes);
}
