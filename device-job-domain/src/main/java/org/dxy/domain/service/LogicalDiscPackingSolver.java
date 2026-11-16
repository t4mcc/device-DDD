package org.dxy.domain.service;

import java.util.List;

/** 依据容量向量求解最少逻辑盘组合，不创建或修改聚合。 */
public interface LogicalDiscPackingSolver {

    LogicalDiscPackingPlan solve(List<Long> blockSizes, List<LogicalDiscPackingCapacity> existingDiscs,
                                 long newDiscCapacityBytes);
}
