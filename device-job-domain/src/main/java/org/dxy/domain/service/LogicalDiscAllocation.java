package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 值对象：一个文件的完整分配结果。
 * <p>一个文件可以使用任意数量逻辑盘，文件块不允许拆分。</p>
 * <p>usedDiscs 只包含实际承载盘；changedDiscs 还包含未承载本文件但因尾部不足而封盘的盘。</p>
 */
public record LogicalDiscAllocation(
        List<LogicalDisc> usedDiscs,
        List<LogicalDisc> changedDiscs,
        List<FileBlock> blocks
) {

    public LogicalDiscAllocation {
        if (usedDiscs == null || usedDiscs.isEmpty()) {
            throw new IllegalArgumentException("分配结果必须包含实际承载文件块的逻辑盘");
        }
        if (blocks == null || blocks.isEmpty()) {
            throw new IllegalArgumentException("分配结果必须包含文件块");
        }
        if (changedDiscs == null || changedDiscs.isEmpty()) {
            throw new IllegalArgumentException("分配结果必须包含变更逻辑盘");
        }
        usedDiscs = uniqueDiscs(usedDiscs);
        changedDiscs = uniqueDiscs(changedDiscs);
        blocks = List.copyOf(blocks);
        if (blocks.stream().anyMatch(block -> block.getLogicalDiscId() == null)) {
            throw new IllegalArgumentException("分配结果中的文件块必须具有逻辑盘位置");
        }
        FileId fileId = blocks.get(0).getFileId();
        if (blocks.stream().anyMatch(block -> !fileId.equals(block.getFileId()))) {
            throw new IllegalArgumentException("分配结果中的文件块必须属于同一文件");
        }
    }

    private static List<LogicalDisc> uniqueDiscs(List<LogicalDisc> discs) {
        var byId = new LinkedHashMap<LogicalDiscId, LogicalDisc>();
        for (LogicalDisc disc : discs) {
            byId.putIfAbsent(disc.getLogicalDiscId(), disc);
        }
        return List.copyOf(byId.values());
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
