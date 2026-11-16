package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.entity.FileBlock;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 值对象：一个文件的完整分配结果。
 * <p>一个文件可以使用任意数量逻辑盘，文件块不允许拆分。</p>
 * <p>结果以实际块位置为事实源；{@code usedDiscs} 同时是本次发生容量变更的盘集合。</p>
 */
public record LogicalDiscAllocation(
        List<LogicalDisc> usedDiscs,
        List<FileBlock> blocks
) {

    public LogicalDiscAllocation {
        if (usedDiscs == null || usedDiscs.isEmpty()) {
            throw new IllegalArgumentException("分配结果必须包含实际承载文件块的逻辑盘");
        }
        if (blocks == null || blocks.isEmpty()) {
            throw new IllegalArgumentException("分配结果必须包含文件块");
        }
        usedDiscs = List.copyOf(usedDiscs);
        blocks = List.copyOf(blocks);
        if (blocks.stream().anyMatch(block -> block.getLogicalDiscId() == null)) {
            throw new IllegalArgumentException("分配结果中的文件块必须具有逻辑盘位置");
        }
    }

    /** 应用层持久化视图，避免领域结果另存一份相同盘集合。 */
    public List<LogicalDisc> changedDiscs() {
        return usedDiscs;
    }

    /** 文件是否跨盘。 */
    public boolean crossDisc() {
        Set<?> logicalDiscIds = blocks.stream()
                .map(FileBlock::getLogicalDiscId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return logicalDiscIds.size() > 1;
    }
}
