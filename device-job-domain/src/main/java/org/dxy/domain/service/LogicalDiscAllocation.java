package org.dxy.domain.service;

import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.util.List;

/**
 * 值对象：单个逻辑盘的文件块分配结果。
 * <p>文件块允许跨多个逻辑盘，因此一次文件入盘可能产生多个分配结果。</p>
 */
public record LogicalDiscAllocation(
        LogicalDiscId logicalDiscId,
        List<FileBlock> allocatedBlocks,
        List<FileBlock> remainingBlocks,
        long startOffsetBytes,
        long occupiedBytes
) {

    public LogicalDiscAllocation {
        if (logicalDiscId == null) {
            throw new IllegalArgumentException("逻辑盘ID不能为空");
        }
        if (allocatedBlocks == null || remainingBlocks == null) {
            throw new IllegalArgumentException("分配结果不能为空");
        }
        if (startOffsetBytes < 0) {
            throw new IllegalArgumentException("起始偏移不能小于0");
        }
        if (occupiedBytes < 0) {
            throw new IllegalArgumentException("占用空间不能小于0");
        }
        if (allocatedBlocks.isEmpty()) {
            if (occupiedBytes != 0) {
                throw new IllegalArgumentException("没有分配文件块时占用空间必须为0");
            }
        } else {
            long nextOffset = startOffsetBytes;
            for (FileBlock block : allocatedBlocks) {
                if (block.getLogicalDiscId() == null
                        || !logicalDiscId.equals(block.getLogicalDiscId())) {
                    throw new IllegalArgumentException("文件块未分配到目标逻辑盘: " + block.getBlockId().value());
                }
                if (block.getStartOffsetBytes() == null || block.getAllocatedSize() == null) {
                    throw new IllegalArgumentException("文件块未分配逻辑盘地址: " + block.getBlockId().value());
                }
                if (block.getStartOffsetBytes() != nextOffset) {
                    throw new IllegalArgumentException("文件块起始地址不连续: " + block.getBlockId().value());
                }
                nextOffset = block.nextOffset();
            }
            if (nextOffset - startOffsetBytes != occupiedBytes) {
                throw new IllegalArgumentException("文件块占用空间与分配结果不一致");
            }
        }
        allocatedBlocks = List.copyOf(allocatedBlocks);
        remainingBlocks = List.copyOf(remainingBlocks);
    }

    /** 本段分配后的下一个分配位置。 */
    public long endOffsetBytes() {
        return Math.addExact(startOffsetBytes, occupiedBytes);
    }
}
