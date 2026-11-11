package org.dxy.domain.service;

import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.util.List;

/**
 * 逻辑盘地址分配领域服务。
 * <p>负责决定“当前逻辑盘能容纳哪些文件块”，并把能容纳的前缀块分配到该盘；
 * 剩余块由应用层继续分配到后续逻辑盘。文件本身允许跨多个逻辑盘。</p>
 * <p>两条规则相互独立：</p>
 * <ul>
 *   <li>顺序追加：从逻辑盘当前分配位置开始放置文件块；</li>
 *   <li>64KB 对齐：每个文件块占用按其大小向上对齐后的地址空间。</li>
 * </ul>
 */
public interface LogicalDiscAllocationService {

    /**
     * 尝试把文件块按顺序分配到指定逻辑盘。
     * <p>只分配当前逻辑盘剩余容量能够容纳的前缀块；放不下的块保留在 {@code remainingBlocks}，
     * 且不会被修改。分配成功会写入块的 {@code logicalDiscId}、{@code logicalOffset} 和 {@code allocatedSize}。</p>
     *
     * @param logicalDiscId    目标逻辑盘
     * @param startOffsetBytes 当前逻辑盘的下一个分配地址
     * @param availableBytes   当前逻辑盘剩余可用地址空间
     * @param blocks           待分配文件块，必须属于同一个文件
     * @return 本次分配结果和剩余文件块
     */
    LogicalDiscAllocation allocate(LogicalDiscId logicalDiscId,
                                   long startOffsetBytes,
                                   long availableBytes,
                                   List<FileBlock> blocks);
}
