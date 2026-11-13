package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.entity.FileBlock;

import java.util.List;

/**
 * 值对象：一个文件的完整分配结果。
 * <p>一个文件可以使用任意数量逻辑盘，文件块不允许拆分。</p>
 * <p>{@code changedDiscs} 包含需要持久化/发布事件的盘；{@code usedDiscs} 只包含实际承载本文件块的盘。</p>
 */
public record LogicalDiscAllocation(
        List<LogicalDisc> changedDiscs,
        List<LogicalDisc> usedDiscs,
        List<FileBlock> blocks
) {

    public LogicalDiscAllocation {
        if (changedDiscs == null || changedDiscs.isEmpty()) {
            throw new IllegalArgumentException("分配结果必须包含变更的逻辑盘");
        }
        if (usedDiscs == null || usedDiscs.isEmpty()) {
            throw new IllegalArgumentException("分配结果必须包含实际承载文件块的逻辑盘");
        }
        if (blocks == null || blocks.isEmpty()) {
            throw new IllegalArgumentException("分配结果必须包含文件块");
        }
        changedDiscs = List.copyOf(changedDiscs);
        usedDiscs = List.copyOf(usedDiscs);
        blocks = List.copyOf(blocks);
    }

    /** 文件是否跨盘。 */
    public boolean crossDisc() {
        return usedDiscs.size() > 1;
    }
}
