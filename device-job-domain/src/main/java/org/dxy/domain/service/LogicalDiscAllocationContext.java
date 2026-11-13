package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.LogicalDisc;
import java.util.List;

/**
 * 逻辑盘分配上下文。
 * <p>由应用层实现，提供已加载并加锁的候选逻辑盘，并在候选耗尽时创建下一张盘对象。</p>
 */
public interface LogicalDiscAllocationContext {

    /** 按剩余容量降序提供已加载并锁定的 OPEN 逻辑盘。 */
    List<LogicalDisc> candidates();

    /** 创建并返回下一张逻辑盘；由应用层负责生成 ID 和容量规格。 */
    LogicalDisc createNext();
}
