package org.dxy.domain.service;

import org.dxy.domain.model.entity.FileBlock;

import java.util.List;

/**
 * 逻辑盘分配领域服务。
 * <p>负责文件块的单盘/跨盘分配规则：</p>
 * <ul>
 *   <li>优先使用剩余容量最大的已锁定 OPEN 逻辑盘；</li>
 *   <li>整文件放得下时只使用一张逻辑盘；</li>
 *   <li>跨盘时按块大小降序搜索，严格优先使用数量最少的逻辑盘组合；</li>
 *   <li>盘数相同时优先复用已有 OPEN 逻辑盘，再比较所选盘的剩余容量；</li>
 *   <li>单个文件块不拆分。</li>
 * </ul>
 * <p>领域服务只决定何时使用/创建/封盘，不负责持久化；创建逻辑盘通过
 * {@link LogicalDiscAllocationContext} 委托给应用层。</p>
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
