package org.dxy.domain.service.impl;

import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.service.LogicalDiscAllocation;
import org.dxy.domain.service.LogicalDiscAllocationService;

import java.util.List;

/**
 * 逻辑盘地址分配：顺序追加 + 64KB 对齐。
 */
public class LogicalDiscAllocationServiceImpl implements LogicalDiscAllocationService {

    /** 文件块地址空间对齐粒度：64KB。 */
    private static final long BLOCK_ALIGNMENT_BYTES = 64 * 1024;

    @Override
    public LogicalDiscAllocation allocate(long startOffsetBytes, List<FileBlock> blocks) {
        if (startOffsetBytes < 0) {
            throw new IllegalArgumentException("起始偏移不能小于0");
        }
        if (blocks == null || blocks.isEmpty()) {
            throw new IllegalArgumentException("文件块列表不能为空");
        }
        FileBlock first = blocks.get(0);
        long cursor = startOffsetBytes;
        for (FileBlock block : blocks) {
            if (!first.getLogicalDiscId().equals(block.getLogicalDiscId())
                    || !first.getFileId().equals(block.getFileId())) {
                throw new IllegalArgumentException("同一次分配的文件块必须属于同一逻辑盘和文件: "
                        + block.getBlockId().value());
            }
            long allocatedSize = allocatedBytes(block.getBlockSize());
            block.assignAllocation(cursor, allocatedSize);
            cursor = Math.addExact(cursor, allocatedSize);
        }
        return new LogicalDiscAllocation(blocks, startOffsetBytes, cursor - startOffsetBytes);
    }

    /** 文件块按 64KB 向上对齐后的地址空间。 */
    private long allocatedBytes(long blockSizeBytes) {
        long remainder = blockSizeBytes % BLOCK_ALIGNMENT_BYTES;
        if (remainder == 0) {
            return blockSizeBytes;
        }
        return Math.addExact(blockSizeBytes, BLOCK_ALIGNMENT_BYTES - remainder);
    }
}
