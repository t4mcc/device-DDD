package org.dxy.domain.service;

import org.dxy.domain.model.entity.FileBlock;

import java.util.List;

/**
 * 逻辑盘分配领域服务。
 * <p>负责按已有盘优先填充的原则分配文件块：</p>
 * <ul>
 *   <li>优先最小化分配后已有 OPEN 逻辑盘的剩余容量，避免只有满盘才刻录时留下不可利用空间；</li>
 *   <li>已有盘利用率相同时优先减少新建盘数量，再比较实际使用盘数量；</li>
 *   <li>单个 FileBlock 不拆分，但同一文件的不同 FileBlock 可以分布到多张盘。</li>
 * </ul>
 * <p>领域服务只决定何时使用/创建/封盘，不负责持久化；候选盘由应用层锁定，新盘仅在最终计划选中后通过
 * {@link LogicalDiscAllocationContext} 委托创建。</p>
 */
public interface LogicalDiscAllocationService {

    /**
     * 将一个文件的全部文件块分配到逻辑盘。
     *
     * @param context 应用层提供的已锁定候选盘和创建上下文
     * @param blocks  文件块，必须属于同一个文件
     * @return 使用的逻辑盘和已分配地址的文件块
     */
    LogicalDiscAllocation allocate(LogicalDiscAllocationContext context, List<FileBlock> blocks);
}
