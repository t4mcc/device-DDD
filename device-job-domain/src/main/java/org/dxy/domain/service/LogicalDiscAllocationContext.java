package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.LogicalDisc;
import java.util.List;

/**
 * 逻辑盘分配上下文。
 * <p>由应用层实现，提供已加载并加锁的候选盘和新盘容量；只有最终分配计划选中新盘时才创建聚合。</p>
 */
public interface LogicalDiscAllocationContext {

    /** 按剩余容量降序提供已加载并锁定的 OPEN 逻辑盘。 */
    List<LogicalDisc> candidates();

    /** 新建逻辑盘的容量。 */
    long newDiscCapacityBytes();

    /** 按最终计划创建逻辑盘；由应用层负责生成 ID 和容量规格。 */
    LogicalDisc createNext();
}
