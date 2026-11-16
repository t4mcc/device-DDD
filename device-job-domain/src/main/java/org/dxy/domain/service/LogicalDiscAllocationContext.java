package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.LogicalDisc;
import java.util.List;

/**
 * 逻辑盘分配上下文。
 * <p>由应用层实现，提供已加载并加锁的候选盘和新盘容量；已有盘用尽且仍有待分配块时创建新盘。</p>
 */
public interface LogicalDiscAllocationContext {

    /** 按 ID 升序提供已加载并锁定的 OPEN 逻辑盘。 */
    List<LogicalDisc> candidates();

    /** 新建逻辑盘的容量。 */
    long newDiscCapacityBytes();

    /** 按需创建下一张逻辑盘；由应用层负责生成 ID 和容量规格。 */
    LogicalDisc createNext();
}
