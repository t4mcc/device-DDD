package org.dxy.domain.service.impl;

import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.BlockLocation;
import org.dxy.domain.service.LogicalDiscAllocation;
import org.dxy.domain.service.LogicalDiscAllocationContext;
import org.dxy.domain.service.LogicalDiscAllocationService;
import org.dxy.domain.service.LogicalDiscPackingPlan;
import org.dxy.domain.service.LogicalDiscPackingCapacity;
import org.dxy.domain.service.LogicalDiscPackingSolver;
import org.dxy.domain.service.LogicalDiscAllocationStrategy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 逻辑盘分配领域服务：优先填满已有 OPEN 盘，跨盘方案由纯容量求解器决定。 */
public class LogicalDiscAllocationServiceImpl implements LogicalDiscAllocationService {

    /**
     * 只负责“如何分配”，不负责查询数据库和保存数据。
     * 候选逻辑盘、策略容量以及新盘创建能力都由应用层通过 Context 提供。
     */
    private final LogicalDiscAllocationStrategy allocationStrategy;

    public LogicalDiscAllocationServiceImpl() {
        this(new DefaultLogicalDiscAllocationStrategy(new BranchAndBoundLogicalDiscPackingSolver()));
    }

    public LogicalDiscAllocationServiceImpl(LogicalDiscPackingSolver packingSolver) {
        this(new DefaultLogicalDiscAllocationStrategy(packingSolver));
    }

    public LogicalDiscAllocationServiceImpl(LogicalDiscAllocationStrategy allocationStrategy) {
        if (allocationStrategy == null) {
            throw new IllegalArgumentException("逻辑盘分配策略不能为空");
        }
        this.allocationStrategy = allocationStrategy;
    }

    @Override
    public LogicalDiscAllocation allocate(LogicalDiscAllocationContext context, List<FileBlock> blocks) {
        validate(context, blocks);

        // 保留上游块顺序；计划索引和最终位置都与输入 FileBlock 顺序一致。
        List<FileBlock> allocationOrder = new ArrayList<>(blocks);

        // candidates 是应用层已经查询并加锁的 OPEN 逻辑盘。
        // 这里只排序副本，不改变 Context 内部的候选盘列表。
        List<LogicalDisc> candidates = new ArrayList<>(context.candidates());
        candidates.sort(Comparator.comparingLong(LogicalDisc::getRemainingBytes).reversed()
                .thenComparing(disc -> disc.getLogicalDiscId().value()));
        // 文件不能因为“一张新盘可以完整容纳”就跳过已有 OPEN 盘。
        // 只有先把已有盘的可用空间尽量填满，才能避免留下无法再利用的碎片。
        // 一个 FileBlock 不可拆分，但同一文件的不同 FileBlock 可以落在不同逻辑盘。
        long newDiscCapacity = context.newDiscCapacityBytes();
        if (newDiscCapacity <= 0) {
            throw new IllegalArgumentException("新逻辑盘容量必须大于0");
        }

        // 策略只接收纯容量数据，不接触 FileBlock、LogicalDisc、仓储或事务。
        List<Long> blockSizes = allocationOrder.stream()
                .map(block -> block.getBlockSize().allocatedBytes()).toList();
        List<LogicalDiscPackingCapacity> discCapacities = candidates.stream()
                .map(disc -> new LogicalDiscPackingCapacity(
                        disc.getUsedBytes(), disc.getRemainingBytes(), disc.getCapacityBytes()))
                .toList();
        LogicalDiscPackingPlan plan = allocationStrategy.allocate(blockSizes, discCapacities, newDiscCapacity);
        // solver 返回的是“每个块的下标放入哪个箱子”的纯计划。
        // 这里再次校验，防止任何 solver 实现遗漏或重复分配文件块。
        plan.validateCoverage(allocationOrder.size());
        // 将纯计划翻译成真实 LogicalDisc -> FileBlock 列表，之后才修改聚合。
        Map<LogicalDisc, List<FileBlock>> allocations = materializePlan(context, candidates, allocationOrder, plan);
        return apply(allocations, blocks);
    }

    private LogicalDisc createDisc(LogicalDiscAllocationContext context) {
        // 只有单盘方案确认需要新盘，或最终装箱计划选择了新盘，
        // 才调用这里创建真实聚合；搜索过程中的虚拟盘不会被持久化。
        LogicalDisc disc = context.createNext();
        if (disc == null) {
            throw new IllegalStateException("分配上下文未能创建逻辑盘");
        }
        return disc;
    }

    private Map<LogicalDisc, List<FileBlock>> materializePlan(LogicalDiscAllocationContext context,
                                                               List<LogicalDisc> candidates,
                                                               List<FileBlock> blocks,
                                                               LogicalDiscPackingPlan plan) {
        Map<LogicalDisc, List<FileBlock>> result = new LinkedHashMap<>();
        for (LogicalDiscPackingPlan.Bin bin : plan.bins()) {
            // existingDiscIndex >= 0 表示候选列表中的已有盘；负数表示新盘。
            LogicalDisc disc = bin.isNewDisc()
                    ? createDisc(context)
                    : candidates.get(bin.existingDiscIndex());
            // 计划中的下标对应 allocationOrder；不能回到原始 blocks 顺序，
            // 否则 solver 对排序后的块做出的决定会落到错误的 FileBlock 上。
            List<FileBlock> assigned = bin.blockIndexes().stream().map(blocks::get).toList();
            result.computeIfAbsent(disc, ignored -> new ArrayList<>()).addAll(assigned);
        }
        return result;
    }

    private LogicalDiscAllocation apply(Map<LogicalDisc, List<FileBlock>> byDisc,
                                        List<FileBlock> blocks) {
        List<LogicalDisc> usedDiscs = new ArrayList<>();
        for (Map.Entry<LogicalDisc, List<FileBlock>> entry : byDisc.entrySet()) {
            LogicalDisc disc = entry.getKey();
            // 一个逻辑盘内的块从当前 usedBytes 开始连续写入。
            // offset 只存在于本次内存计算中，最终位置保存到每个 FileBlock。
            long offset = disc.getUsedBytes();
            // occupiedBytes 是按 64KB 对齐后的实际盘空间；
            // fileBytes 是原始文件块大小，两者不能混用。
            long occupiedBytes = 0L;
            long fileBytes = 0L;
            for (FileBlock block : entry.getValue()) {
                try {
                    // 块不可拆分：一个 FileBlock 只会得到一个 BlockLocation。
                    block.assignTo(BlockLocation.of(disc.getLogicalDiscId(), offset));
                    long allocatedBytes = block.getBlockSize().allocatedBytes();
                    offset = Math.addExact(offset, allocatedBytes);
                    occupiedBytes = Math.addExact(occupiedBytes, allocatedBytes);
                    fileBytes = Math.addExact(fileBytes, block.getBlockSize().value());
                } catch (ArithmeticException ex) {
                    throw new DomainException("逻辑盘地址空间溢出: " + block.getBlockId().value(), ex);
                }
            }
            // LogicalDisc 只更新自身容量、文件数和生命周期状态；
            // File、FileBlock 以及跨盘关系由应用层在同一事务中保存。
            disc.addFile(fileBytes, occupiedBytes);
            usedDiscs.add(disc);
        }
        return new LogicalDiscAllocation(usedDiscs, blocks);
    }

    private void validate(LogicalDiscAllocationContext context, List<FileBlock> blocks) {
        if (context == null) {
            throw new IllegalArgumentException("逻辑盘分配上下文不能为空");
        }
        if (blocks == null || blocks.isEmpty()) {
            throw new IllegalArgumentException("文件块列表不能为空");
        }
        FileBlock first = blocks.get(0);
        for (FileBlock block : blocks) {
            if (block == null) {
                throw new IllegalArgumentException("文件块不能为空");
            }
            if (!first.getFileId().equals(block.getFileId())) {
                // 一次分配只能处理同一个 File 的全部块，不能把不同文件混在一个计划中。
                throw new IllegalArgumentException("同一次分配的文件块必须属于同一文件: "
                        + block.getBlockId().value());
            }
        }
    }

}
