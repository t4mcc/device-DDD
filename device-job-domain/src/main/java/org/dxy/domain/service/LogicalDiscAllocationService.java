package org.dxy.domain.service;

import org.dxy.domain.model.entity.FileBlock;

import java.util.List;

/**
 * 逻辑盘地址分配领域服务。
 * <p>两条规则相互独立：</p>
 * <ul>
 *   <li>顺序追加：从逻辑盘当前分配位置开始放置文件块；</li>
 *   <li>64KB 对齐：每个文件块占用按其大小向上对齐后的地址空间。</li>
 * </ul>
 */
public interface LogicalDiscAllocationService {

    /**
     * 从 {@code startOffsetBytes} 开始，按顺序为文件块分配逻辑盘地址。
     * <p>分配会直接写入每个文件块的 {@code logicalOffset}。</p>
     */
    LogicalDiscAllocation allocate(long startOffsetBytes, List<FileBlock> blocks);
}
