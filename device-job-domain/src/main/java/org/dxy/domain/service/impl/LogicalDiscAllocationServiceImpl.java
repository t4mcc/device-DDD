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
        List<LogicalDisc> logicalDiscCandidates = new ArrayList<>(context.candidates());
        // 分配顺序固定为盘 ID 升序，不按剩余空间重新挑盘。
        logicalDiscCandidates.sort(Comparator.comparing(
                logicalDisc -> logicalDisc.getLogicalDiscId().value()));
        List<LogicalDisc> usedLogicalDiscs = new ArrayList<>();
        List<LogicalDisc> changedLogicalDiscs = new ArrayList<>();
        int logicalDiscCandidateIndex = 0;
        // 只在成功放入一个块后推进；当前盘放不下时，下一张盘会重试同一个块。
        int blockIndex = 0;

        while (blockIndex < blocks.size()) {
            // 先依次使用已有 OPEN 盘；已有盘耗尽后才按需创建新盘。
            LogicalDisc logicalDisc = logicalDiscCandidateIndex < logicalDiscCandidates.size()
                    ? logicalDiscCandidates.get(logicalDiscCandidateIndex++) : createLogicalDisc(context);
            // 容量统一使用 long 字节数；BlockSize 已负责把每个块向上对齐到 64 KiB。
            long remainingBytes = logicalDisc.getRemainingBytes();
            // occupiedBytes 是本文件在当前逻辑盘上暂存的对齐占用，结算前不改动聚合的 usedBytes。
            long occupiedBytes = 0L;
            long fileBytes = 0L;

            // 按输入顺序连续放块；遇到第一个放不下的块就停止，不跳过它去尝试后续小块。
            while (blockIndex < blocks.size()) {
                FileBlock block = blocks.get(blockIndex);
                // Block 原始大小可能未对齐，比较时使用向上对齐后的字节占用。
                long blockAllocatedBytes = block.getBlockSize().allocatedBytes();
                long availableBytes = remainingBytes - occupiedBytes;
                if (blockAllocatedBytes > availableBytes) {
                    break;
                }
                // 起始地址等于逻辑盘已有占用加上本轮暂存占用，两者均为字节。
                long startOffsetBytes = Math.addExact(logicalDisc.getUsedBytes(), occupiedBytes);
                block.assignTo(BlockLocation.of(logicalDisc.getLogicalDiscId(),
                        startOffsetBytes));
                occupiedBytes = Math.addExact(occupiedBytes, blockAllocatedBytes);
                // fileBytes 记录原始大小，occupiedBytes 记录对齐后的字节占用，两者不可混用。
                fileBytes = Math.addExact(fileBytes, block.getBlockSize().value());
                blockIndex++;
            }

            if (occupiedBytes > 0L) {
                // 每个文件在每张盘只调用一次 addFile，避免 fileCount 按块数增加。
                logicalDisc.addFile(fileBytes, occupiedBytes);
                usedLogicalDiscs.add(logicalDisc);
            }
            // 仍有块未分配表示当前盘放不下下一完整块；封盘后外层循环换盘并重试该块。
            // 若所有块已分配则不封盘，未写满的末盘可继续接收之后的文件。
            if (blockIndex < blocks.size()) {
                logicalDisc.seal();
            }
            changedLogicalDiscs.add(logicalDisc);
        }
        return new LogicalDiscAllocation(usedLogicalDiscs, changedLogicalDiscs, blocks);
    }

    private LogicalDisc createLogicalDisc(LogicalDiscAllocationContext context) {
        LogicalDisc logicalDisc = context.createNext();
        // 新盘必须是空的 OPEN 盘，且容量必须与上下文约定一致。
        if (logicalDisc == null || !logicalDisc.isOpen()
                || logicalDisc.getCapacityBytes() != context.newDiscCapacityBytes()
                || logicalDisc.getUsedBytes() != 0L) {
            throw new IllegalStateException("分配上下文未能创建符合容量规格的 OPEN 逻辑盘");
        }
        return logicalDisc;
    }

    /** 完整预校验先于封盘、块地址分配及新盘创建。 */
    private void validate(LogicalDiscAllocationContext context, List<FileBlock> blocks) {
        if (context == null || blocks == null || blocks.isEmpty()) {
            throw new IllegalArgumentException("分配上下文和文件块列表不能为空");
        }
        long capacityBytes = context.newDiscCapacityBytes();
        if (capacityBytes <= 0) {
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
            // 先校验所有块，包括列表后面的块，保证容量错误不会留下已分配地址或封盘副作用。
            if (block.getBlockSize().allocatedBytes() > capacityBytes) {
                throw new AllocationCapacityException("单个文件块超过新逻辑盘容量: "
                        + block.getBlockId().value());
            }
        }
    }
}
