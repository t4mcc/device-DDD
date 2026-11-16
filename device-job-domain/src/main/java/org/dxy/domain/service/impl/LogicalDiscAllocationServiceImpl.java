package org.dxy.domain.service.impl;

import org.dxy.domain.exception.AllocationCapacityException;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.BlockLocation;
import org.dxy.domain.model.vo.id.FileBlockId;
import org.dxy.domain.service.LogicalDiscAllocation;
import org.dxy.domain.service.LogicalDiscAllocationContext;
import org.dxy.domain.service.LogicalDiscAllocationService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/** 顺序入盘：按原始块顺序填充当前盘，下一块放不下时封盘且不回填尾部。 */
public class LogicalDiscAllocationServiceImpl implements LogicalDiscAllocationService {

    @Override
    public LogicalDiscAllocation allocate(LogicalDiscAllocationContext context, List<FileBlock> blocks) {
        validate(context, blocks);
        List<LogicalDisc> candidates = new ArrayList<>(context.candidates());
        candidates.sort(Comparator.comparing(disc -> disc.getLogicalDiscId().value()));
        List<LogicalDisc> usedDiscs = new ArrayList<>();
        List<LogicalDisc> changedDiscs = new ArrayList<>();
        int candidateIndex = 0;
        int blockIndex = 0;

        while (blockIndex < blocks.size()) {
            LogicalDisc disc = candidateIndex < candidates.size()
                    ? candidates.get(candidateIndex++) : createDisc(context);
            long remainingBytes = disc.getRemainingBytes();
            long occupiedBytes = 0L;
            long fileBytes = 0L;

            // 同一文件在每张盘只结算一次，避免 fileCount 按块累加。
            while (blockIndex < blocks.size()) {
                FileBlock block = blocks.get(blockIndex);
                long allocatedBytes = block.getBlockSize().allocatedBytes();
                if (allocatedBytes > remainingBytes - occupiedBytes) {
                    break;
                }
                block.assignTo(BlockLocation.of(disc.getLogicalDiscId(),
                        Math.addExact(disc.getUsedBytes(), occupiedBytes)));
                occupiedBytes = Math.addExact(occupiedBytes, allocatedBytes);
                fileBytes = Math.addExact(fileBytes, block.getBlockSize().value());
                blockIndex++;
            }

            if (occupiedBytes > 0) {
                disc.addFile(fileBytes, occupiedBytes);
                usedDiscs.add(disc);
            }
            // 尚有块未分配说明当前盘放不下下一完整块；真实尾部空间保持不变。
            if (blockIndex < blocks.size()) {
                disc.seal();
            }
            changedDiscs.add(disc);
        }
        return new LogicalDiscAllocation(usedDiscs, changedDiscs, blocks);
    }

    private LogicalDisc createDisc(LogicalDiscAllocationContext context) {
        LogicalDisc disc = context.createNext();
        if (disc == null || !disc.isOpen()
                || disc.getRemainingBytes() < context.newDiscCapacityBytes()) {
            throw new IllegalStateException("分配上下文未能创建符合容量规格的 OPEN 逻辑盘");
        }
        return disc;
    }

    /** 完整预校验先于封盘、块地址分配及新盘创建。 */
    private void validate(LogicalDiscAllocationContext context, List<FileBlock> blocks) {
        if (context == null || blocks == null || blocks.isEmpty()) {
            throw new IllegalArgumentException("分配上下文和文件块列表不能为空");
        }
        long capacity = context.newDiscCapacityBytes();
        if (capacity <= 0) {
            throw new IllegalArgumentException("新逻辑盘容量必须大于0");
        }
        var blockIds = new HashSet<FileBlockId>();
        FileBlock first = blocks.get(0);
        for (FileBlock block : blocks) {
            if (block == null) {
                throw new IllegalArgumentException("文件块不能为空");
            }
            if (!first.getFileId().equals(block.getFileId())) {
                throw new IllegalArgumentException("同一次分配的文件块必须属于同一文件");
            }
            if (!blockIds.add(block.getBlockId())) {
                throw new IllegalArgumentException("文件块ID重复: " + block.getBlockId().value());
            }
            if (block.getLogicalDiscId() != null) {
                throw new IllegalArgumentException("文件块已经分配逻辑盘: " + block.getBlockId().value());
            }
            if (block.getBlockSize().allocatedBytes() > capacity) {
                throw new AllocationCapacityException("单个文件块超过新逻辑盘容量: "
                        + block.getBlockId().value());
            }
        }
    }
}
