package org.dxy.domain.service.impl;

import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.BlockLocation;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.service.LogicalDiscAllocation;
import org.dxy.domain.service.LogicalDiscAllocationService;

import java.util.ArrayList;
import java.util.List;

/**
 * 逻辑盘地址分配：顺序追加 + 按当前盘剩余容量截断。
 * <p>64KB 对齐由 {@code BlockSize} 值对象负责。</p>
 */
public class LogicalDiscAllocationServiceImpl implements LogicalDiscAllocationService {

    @Override
    public LogicalDiscAllocation allocate(LogicalDiscId logicalDiscId,
                                          long startOffsetBytes,
                                          long availableBytes,
                                          List<FileBlock> blocks) {
        if (logicalDiscId == null) {
            throw new IllegalArgumentException("逻辑盘ID不能为空");
        }
        if (startOffsetBytes < 0) {
            throw new IllegalArgumentException("起始偏移不能小于0");
        }
        if (availableBytes < 0) {
            throw new IllegalArgumentException("可用空间不能小于0");
        }
        if (blocks == null || blocks.isEmpty()) {
            throw new IllegalArgumentException("文件块列表不能为空");
        }
        FileBlock first = blocks.get(0);
        List<FileBlock> allocated = new ArrayList<>();
        long cursor = startOffsetBytes;
        int index = 0;
        for (; index < blocks.size(); index++) {
            FileBlock block = blocks.get(index);
            if (!first.getFileId().equals(block.getFileId())) {
                throw new IllegalArgumentException("同一次分配的文件块必须属于同一文件: "
                        + block.getBlockId().value());
            }
            long allocatedSize = block.getBlockSize().allocatedBytes();
            long nextOffset;
            try {
                nextOffset = Math.addExact(cursor, allocatedSize);
            } catch (ArithmeticException ex) {
                throw new DomainException("逻辑盘地址空间溢出: " + block.getBlockId().value(), ex);
            }
            if (nextOffset - startOffsetBytes > availableBytes) {
                break;
            }
            block.assignTo(BlockLocation.of(logicalDiscId, cursor));
            allocated.add(block);
            cursor = nextOffset;
        }
        return new LogicalDiscAllocation(
                logicalDiscId,
                allocated,
                blocks.subList(index, blocks.size()),
                startOffsetBytes,
                cursor - startOffsetBytes);
    }
}
