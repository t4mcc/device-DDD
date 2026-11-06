package org.dxy.domain.service;

import org.dxy.domain.model.entity.FileBlock;

import java.util.List;

/**
 * 值对象：一次文件入盘的文件块分配结果。
 */
public record LogicalDiscAllocation(
        List<FileBlock> blocks,
        long startOffsetBytes,
        long occupiedBytes
) {

    public LogicalDiscAllocation {
        if (blocks == null || blocks.isEmpty()) {
            throw new IllegalArgumentException("文件块分配结果不能为空");
        }
        if (startOffsetBytes < 0) {
            throw new IllegalArgumentException("起始偏移不能小于0");
        }
        if (occupiedBytes <= 0) {
            throw new IllegalArgumentException("占用空间必须大于0");
        }
        long nextOffset = startOffsetBytes;
        for (FileBlock block : blocks) {
            if (block.getLogicalOffset() == null || block.getAllocatedSize() == null) {
                throw new IllegalArgumentException("文件块未分配逻辑盘地址: " + block.getBlockId().value());
            }
            if (block.getLogicalOffset() != nextOffset) {
                throw new IllegalArgumentException("文件块起始地址不连续: " + block.getBlockId().value());
            }
            nextOffset = block.nextOffset();
        }
        if (nextOffset - startOffsetBytes != occupiedBytes) {
            throw new IllegalArgumentException("文件块占用空间与分配结果不一致");
        }
        blocks = List.copyOf(blocks);
    }

    /** 文件结束后的下一个分配位置。 */
    public long endOffsetBytes() {
        return Math.addExact(startOffsetBytes, occupiedBytes);
    }
}
