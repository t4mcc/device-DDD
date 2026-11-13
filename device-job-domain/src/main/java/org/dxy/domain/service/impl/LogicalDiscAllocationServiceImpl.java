package org.dxy.domain.service.impl;

import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.BlockLocation;
import org.dxy.domain.service.LogicalDiscAllocation;
import org.dxy.domain.service.LogicalDiscAllocationContext;
import org.dxy.domain.service.LogicalDiscAllocationService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 逻辑盘分配领域服务：整文件优先单盘；跨盘时精确求解最少使用盘数。
 */
public class LogicalDiscAllocationServiceImpl implements LogicalDiscAllocationService {

    /** 防止精确装箱在异常大输入上无限消耗事务线程。超出预算时拒绝本次分配。 */
    private static final long SEARCH_NODE_BUDGET = 200_000L;

    @Override
    public LogicalDiscAllocation allocate(LogicalDiscAllocationContext context, List<FileBlock> blocks) {
        validate(context, blocks);

        List<FileBlock> allocationOrder = new ArrayList<>(blocks);
        allocationOrder.sort(Comparator.comparingLong(
                (FileBlock block) -> block.getBlockSize().allocatedBytes()).reversed()
                .thenComparing(block -> block.getBlockId().value()));
        List<LogicalDisc> usedDiscs = new ArrayList<>();
        List<LogicalDisc> changedDiscs = new ArrayList<>();
        List<LogicalDisc> candidates = new ArrayList<>(context.candidates());
        candidates.sort(Comparator.comparingLong(LogicalDisc::getRemainingBytes).reversed()
                .thenComparing(disc -> disc.getLogicalDiscId().value()));

        long fileAllocatedBytes = totalAllocatedBytes(blocks);
        LogicalDisc largest = candidates.isEmpty() ? null : candidates.get(0);

        // 场景一：已有 OPEN 逻辑盘能完整容纳文件。
        // 例如文件 10G，某张 OPEN 盘剩余 12G：整文件放入这张盘，不再拆到其他盘。
        if (largest != null && largest.canAccept(fileAllocatedBytes)) {
            Map<LogicalDisc, List<FileBlock>> byDisc = Map.of(largest, allocationOrder);
            applyAllocations(byDisc, usedDiscs, changedDiscs);
            return new LogicalDiscAllocation(changedDiscs, usedDiscs, blocks);
        }

        // 场景二：已有 OPEN 逻辑盘都无法完整容纳文件，但新盘可以完整容纳文件。
        // 例如文件 10G，5 张 OPEN 盘各剩余 2G，而新逻辑盘容量为 20G：
        // 必须新建一张盘并按单盘文件处理，不能把文件拆到 5 张旧盘。
        LogicalDisc newDisc = context.createNext();
        if (newDisc == null) {
            throw new IllegalStateException("分配上下文未能创建逻辑盘");
        }
        if (newDisc.canAccept(fileAllocatedBytes)) {
            Map<LogicalDisc, List<FileBlock>> byDisc = Map.of(newDisc, allocationOrder);
            applyAllocations(byDisc, usedDiscs, changedDiscs);
            return new LogicalDiscAllocation(changedDiscs, usedDiscs, blocks);
        }

        // 场景三：已有盘和新盘都无法完整容纳文件，进入精确最少盘数装箱。
        AllocationPlan plan = findMinimumDiscPlan(candidates, allocationOrder, newDisc.getCapacityBytes());
        Map<LogicalDisc, List<FileBlock>> byDisc = materializePlan(context, candidates, newDisc, plan);
        applyAllocations(byDisc, usedDiscs, changedDiscs);
        return new LogicalDiscAllocation(changedDiscs, usedDiscs, blocks);
    }

    /**
     * 使用分支限界搜索求解严格的字典序目标：盘数最少、创建新盘最少、所选盘总剩余容量最少。
     * 新盘在搜索阶段只是容量相同的虚拟盘，避免为未被选中的方案创建聚合。
     */
    private AllocationPlan findMinimumDiscPlan(List<LogicalDisc> candidates,
                                                List<FileBlock> blocks,
                                                long newDiscCapacity) {
        for (FileBlock block : blocks) {
            if (block.getBlockSize().allocatedBytes() > newDiscCapacity) {
                throw new DomainException("单个文件块超过逻辑盘容量: " + block.getBlockId().value());
            }
        }

        List<SearchBin> bins = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++) {
            bins.add(SearchBin.existing(candidates.get(i), i));
        }
        SearchState state = new SearchState(newDiscCapacity);
        search(blocks, 0, bins, state);
        if (state.best == null) {
            throw new DomainException("文件无法分配到逻辑盘");
        }
        return state.best;
    }

    private void search(List<FileBlock> blocks, int index, List<SearchBin> bins, SearchState state) {
        if (++state.nodes > SEARCH_NODE_BUDGET) {
            throw new DomainException("逻辑盘最少数量求解超出计算预算");
        }
        if (index == blocks.size()) {
            AllocationPlan candidate = AllocationPlan.from(bins);
            if (state.best == null || candidate.compareTo(state.best) < 0) {
                state.best = candidate;
            }
            return;
        }

        long remainingBytes = 0L;
        for (int i = index; i < blocks.size(); i++) {
            remainingBytes = Math.addExact(remainingBytes, blocks.get(i).getBlockSize().allocatedBytes());
        }
        long availableBytes = 0L;
        for (SearchBin bin : bins) {
            availableBytes = Math.addExact(availableBytes, bin.remaining);
        }
        long uncoveredBytes = remainingBytes > availableBytes ? remainingBytes - availableBytes : 0L;
        long minimumAdditionalBins = divideCeiling(uncoveredBytes, state.newDiscCapacity);
        int currentUsedBins = (int) bins.stream().filter(SearchBin::used).count();
        if (state.best != null && currentUsedBins + minimumAdditionalBins > state.best.discCount) {
            return;
        }

        FileBlock block = blocks.get(index);
        long blockBytes = block.getBlockSize().allocatedBytes();
        long previousRemaining = Long.MIN_VALUE;
        for (int i = 0; i < bins.size(); i++) {
            SearchBin bin = bins.get(i);
            if (!bin.used() && bin.remaining == previousRemaining) {
                continue;
            }
            if (bin.remaining < blockBytes) {
                continue;
            }
            previousRemaining = bin.remaining;
            bin.assign(block);
            search(blocks, index + 1, bins, state);
            bin.removeLast();
        }

        // 新盘彼此同构，只在最后一个虚拟新盘上追加一个新分支，避免重复排列。
        SearchBin newBin = SearchBin.newDisc(state.newDiscCapacity);
        newBin.assign(block);
        bins.add(newBin);
        search(blocks, index + 1, bins, state);
        bins.remove(bins.size() - 1);
    }

    private Map<LogicalDisc, List<FileBlock>> materializePlan(LogicalDiscAllocationContext context,
                                                               List<LogicalDisc> candidates,
                                                               LogicalDisc firstNewDisc,
                                                               AllocationPlan plan) {
        Map<LogicalDisc, List<FileBlock>> byDisc = new LinkedHashMap<>();
        boolean firstNewDiscUsed = false;
        for (BinAssignment assignment : plan.assignments) {
            LogicalDisc disc;
            if (assignment.existingIndex >= 0) {
                disc = candidates.get(assignment.existingIndex);
            } else if (!firstNewDiscUsed) {
                disc = firstNewDisc;
                firstNewDiscUsed = true;
            } else {
                disc = context.createNext();
            }
            if (disc == null) {
                throw new IllegalStateException("分配上下文未能创建逻辑盘");
            }
            byDisc.computeIfAbsent(disc, ignored -> new ArrayList<>()).addAll(assignment.blocks);
        }
        return byDisc;
    }

    private long divideCeiling(long value, long divisor) {
        if (value <= 0) {
            return 0L;
        }
        return (value - 1L) / divisor + 1L;
    }

    private static final class SearchState {
        private final long newDiscCapacity;
        private long nodes;
        private AllocationPlan best;

        private SearchState(long newDiscCapacity) {
            this.newDiscCapacity = newDiscCapacity;
        }
    }

    private static final class SearchBin {
        private final int existingIndex;
        private long remaining;
        private final List<FileBlock> blocks = new ArrayList<>();

        private SearchBin(int existingIndex, long capacity) {
            this.existingIndex = existingIndex;
            this.remaining = capacity;
        }

        private static SearchBin existing(LogicalDisc disc, int index) {
            return new SearchBin(index, disc.getRemainingBytes());
        }

        private static SearchBin newDisc(long capacity) {
            return new SearchBin(-1, capacity);
        }

        private boolean used() {
            return !blocks.isEmpty();
        }

        private void assign(FileBlock block) {
            long size = block.getBlockSize().allocatedBytes();
            remaining -= size;
            blocks.add(block);
        }

        private void removeLast() {
            FileBlock block = blocks.remove(blocks.size() - 1);
            remaining += block.getBlockSize().allocatedBytes();
        }
    }

    private static final class AllocationPlan {
        private final List<BinAssignment> assignments;
        private final int discCount;
        private final int newDiscCount;
        private final long totalRemaining;

        private AllocationPlan(List<BinAssignment> assignments, int discCount,
                               int newDiscCount, long totalRemaining) {
            this.assignments = assignments;
            this.discCount = discCount;
            this.newDiscCount = newDiscCount;
            this.totalRemaining = totalRemaining;
        }

        private static AllocationPlan from(List<SearchBin> bins) {
            List<BinAssignment> assignments = new ArrayList<>();
            int newDiscCount = 0;
            long totalRemaining = 0L;
            for (int i = 0; i < bins.size(); i++) {
                SearchBin bin = bins.get(i);
                if (!bin.used()) {
                    continue;
                }
                int existingIndex = bin.existingIndex;
                if (existingIndex < 0) {
                    newDiscCount++;
                }
                totalRemaining = Math.addExact(totalRemaining, bin.remaining);
                assignments.add(new BinAssignment(existingIndex, List.copyOf(bin.blocks)));
            }
            return new AllocationPlan(assignments, assignments.size(), newDiscCount, totalRemaining);
        }

        private int compareTo(AllocationPlan other) {
            int result = Integer.compare(discCount, other.discCount);
            if (result == 0) {
                result = Integer.compare(newDiscCount, other.newDiscCount);
            }
            if (result == 0) {
                result = Long.compare(totalRemaining, other.totalRemaining);
            }
            return result;
        }
    }

    private record BinAssignment(int existingIndex, List<FileBlock> blocks) {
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
                throw new IllegalArgumentException("同一次分配的文件块必须属于同一文件: "
                        + block.getBlockId().value());
            }
        }
    }

    /** 计算文件按每个块独立对齐后的总占用空间。 */
    private long totalAllocatedBytes(List<FileBlock> blocks) {
        long total = 0L;
        for (FileBlock block : blocks) {
            try {
                total = Math.addExact(total, block.getBlockSize().allocatedBytes());
            } catch (ArithmeticException ex) {
                throw new DomainException("文件分配空间溢出: " + block.getBlockId().value(), ex);
            }
        }
        return total;
    }

    /** 对每个使用盘按分配顺序连续写入块位置，再一次性更新该盘的文件数和容量。 */
    private void applyAllocations(Map<LogicalDisc, List<FileBlock>> byDisc,
                                  List<LogicalDisc> usedDiscs,
                                  List<LogicalDisc> changedDiscs) {
        for (Map.Entry<LogicalDisc, List<FileBlock>> entry : byDisc.entrySet()) {
            LogicalDisc disc = entry.getKey();
            List<FileBlock> assigned = entry.getValue();
            long offset = disc.getUsedBytes();
            long occupiedBytes = 0L;
            long fileBytes = 0L;
            for (FileBlock block : assigned) {
                try {
                    block.assignTo(BlockLocation.of(disc.getLogicalDiscId(), offset));
                    long allocatedBytes = block.getBlockSize().allocatedBytes();
                    offset = Math.addExact(offset, allocatedBytes);
                    occupiedBytes = Math.addExact(occupiedBytes, allocatedBytes);
                    fileBytes = Math.addExact(fileBytes, block.getBlockSize().value());
                } catch (ArithmeticException ex) {
                    throw new DomainException("逻辑盘地址空间溢出: " + block.getBlockId().value(), ex);
                }
            }
            disc.addFile(fileBytes, occupiedBytes);
            usedDiscs.add(disc);
            changedDiscs.add(disc);
        }
    }

}
