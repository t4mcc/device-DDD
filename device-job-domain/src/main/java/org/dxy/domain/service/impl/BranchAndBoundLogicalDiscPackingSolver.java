package org.dxy.domain.service.impl;

import org.dxy.domain.exception.AllocationCapacityException;
import org.dxy.domain.exception.AllocationSearchBudgetExceededException;
import org.dxy.domain.service.LogicalDiscPackingCandidate;
import org.dxy.domain.service.LogicalDiscPackingCapacity;
import org.dxy.domain.service.LogicalDiscPackingPlan;
import org.dxy.domain.service.LogicalDiscPackingScore;
import org.dxy.domain.service.LogicalDiscPackingScorePolicy;
import org.dxy.domain.service.LogicalDiscPackingSolver;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** BFD 生成上界，再以分支限界确认“优先填充已有盘”的装箱计划。 */
public final class BranchAndBoundLogicalDiscPackingSolver implements LogicalDiscPackingSolver {

    private static final long DEFAULT_SEARCH_NODE_BUDGET = 200_000L;
    private static final BigDecimal MAX_SCORE = BigDecimal.valueOf(100);
    private final long searchNodeBudget;
    private final LogicalDiscPackingScorePolicy scorePolicy;

    public BranchAndBoundLogicalDiscPackingSolver() {
        this(DEFAULT_SEARCH_NODE_BUDGET, new WeightedLogicalDiscPackingScorePolicy());
    }

    public BranchAndBoundLogicalDiscPackingSolver(long searchNodeBudget) {
        this(searchNodeBudget, new WeightedLogicalDiscPackingScorePolicy());
    }

    public BranchAndBoundLogicalDiscPackingSolver(long searchNodeBudget,
                                                  LogicalDiscPackingScorePolicy scorePolicy) {
        if (searchNodeBudget <= 0) {
            throw new IllegalArgumentException("搜索预算必须大于0");
        }
        if (scorePolicy == null) {
            throw new IllegalArgumentException("装箱评分策略不能为空");
        }
        this.searchNodeBudget = searchNodeBudget;
        this.scorePolicy = scorePolicy;
    }

    @Override
    public LogicalDiscPackingPlan solve(List<Long> blockSizes, List<LogicalDiscPackingCapacity> existingDiscs,
                                        long newDiscCapacityBytes) {
        if (blockSizes == null || blockSizes.isEmpty() || existingDiscs == null
                || newDiscCapacityBytes <= 0) {
            throw new IllegalArgumentException("装箱求解输入无效");
        }
        List<Item> items = new ArrayList<>();
        for (int i = 0; i < blockSizes.size(); i++) {
            Long size = blockSizes.get(i);
            if (size == null || size <= 0) {
                throw new IllegalArgumentException("文件块分配容量必须大于0");
            }
            if (size > newDiscCapacityBytes) {
                throw new AllocationCapacityException("单个文件块超过逻辑盘容量: " + size);
            }
            items.add(new Item(i, size));
        }
        State state = new State(items, existingDiscs, newDiscCapacityBytes, scorePolicy);
        state.best = bfdUpperBound(state);
        state.resetBins();
        search(state, 0);
        if (state.best == null) {
            throw new AllocationCapacityException("文件无法分配到逻辑盘");
        }
        return state.best.toPlan(state.items.size());
    }

    private Candidate bfdUpperBound(State state) {
        List<Bin> bins = new ArrayList<>();
        for (int i = 0; i < state.existing.size(); i++) {
            LogicalDiscPackingCapacity capacity = state.existing.get(i);
            bins.add(new Bin(i, capacity.usedBytes(), capacity.remainingBytes(), capacity.effectiveCapacityBytes()));
        }
        for (Item item : state.items) {
            Bin best = null;
            for (Bin bin : bins) {
                if (bin.remaining >= item.size && (best == null || bin.remaining - item.size < best.remaining - item.size)) {
                    best = bin;
                }
            }
            if (best == null) {
                best = new Bin(-1, 0L, state.newCapacity, state.newCapacity);
                bins.add(best);
            }
            best.put(item);
        }
        return Candidate.from(bins, state.scorePolicy);
    }

    private void search(State state, int index) {
        if (++state.nodes > searchNodeBudget) {
            throw new AllocationSearchBudgetExceededException("逻辑盘加权评分搜索超出计算预算");
        }
        // 三个归一化指标均不超过100，因此总分上界也是100；达到满分后无需继续搜索。
        if (state.best.score.totalScore().compareTo(MAX_SCORE) >= 0) {
            return;
        }
        if (index == state.items.size()) {
            Candidate candidate = Candidate.from(state.bins, state.scorePolicy);
            if (candidate.compareTo(state.best) < 0) {
                state.best = candidate;
            }
            return;
        }

        Item item = state.items.get(index);
        long previousRemaining = -1;
        int existingBinCount = state.bins.size();
        for (int binIndex = 0; binIndex < existingBinCount; binIndex++) {
            Bin bin = state.bins.get(binIndex);
            if (bin.remaining < item.size || previousRemaining == bin.remaining) {
                continue;
            }
            previousRemaining = bin.remaining;
            bin.put(item);
            search(state, index + 1);
            bin.remove(item);
        }
        Bin newBin = new Bin(-1, 0L, state.newCapacity, state.newCapacity);
        newBin.put(item);
        state.bins.add(newBin);
        search(state, index + 1);
        state.bins.remove(state.bins.size() - 1);
    }

    private record Item(int index, long size) { }

    private static final class State {
        private final List<Item> items;
        private final List<LogicalDiscPackingCapacity> existing;
        private final long newCapacity;
        private final LogicalDiscPackingScorePolicy scorePolicy;
        private final List<Bin> bins = new ArrayList<>();
        private long nodes;
        private Candidate best;

        private State(List<Item> items, List<LogicalDiscPackingCapacity> existing, long newCapacity,
                      LogicalDiscPackingScorePolicy scorePolicy) {
            this.items = items;
            this.existing = List.copyOf(existing);
            this.newCapacity = newCapacity;
            this.scorePolicy = scorePolicy;
            for (int i = 0; i < existing.size(); i++) {
                LogicalDiscPackingCapacity capacity = existing.get(i);
                bins.add(new Bin(i, capacity.usedBytes(), capacity.remainingBytes(), capacity.effectiveCapacityBytes()));
            }
        }

        private void resetBins() {
            bins.clear();
            for (int i = 0; i < existing.size(); i++) {
                LogicalDiscPackingCapacity capacity = existing.get(i);
                bins.add(new Bin(i, capacity.usedBytes(), capacity.remainingBytes(), capacity.effectiveCapacityBytes()));
            }
        }
    }

    private static final class Bin {
        private final int existingIndex;
        private final long initialUsed;
        private final long effectiveCapacity;
        private long remaining;
        private final List<Item> items = new ArrayList<>();

        private Bin(int existingIndex, long initialUsed, long remaining, long effectiveCapacity) {
            this.existingIndex = existingIndex;
            this.initialUsed = initialUsed;
            this.remaining = remaining;
            this.effectiveCapacity = effectiveCapacity;
        }

        private void put(Item item) {
            remaining -= item.size;
            items.add(item);
        }

        private void remove(Item item) {
            items.remove(items.size() - 1);
            remaining += item.size;
        }

        private long finalUsedBytes() {
            return effectiveCapacity - remaining;
        }
    }

    private static final class Candidate implements Comparable<Candidate> {
        private final List<Bin> bins;
        private final int discCount;
        private final int newCount;
        private final long residual;
        private final LogicalDiscPackingScore score;

        private Candidate(List<Bin> bins, int discCount, int newCount, long residual,
                          LogicalDiscPackingScore score) {
            this.bins = bins;
            this.discCount = discCount;
            this.newCount = newCount;
            this.residual = residual;
            this.score = score;
        }

        private static Candidate from(List<Bin> source, LogicalDiscPackingScorePolicy scorePolicy) {
            List<Bin> selected = source.stream().filter(bin -> !bin.items.isEmpty()).toList();
            int newCount = 0;
            long residual = 0;
            List<Bin> copy = new ArrayList<>();
            long finalUsedBytes = 0;
            long effectiveCapacityBytes = 0;
            for (Bin bin : selected) {
                if (bin.existingIndex < 0) {
                    newCount++;
                }
                residual = Math.addExact(residual, bin.remaining);
                finalUsedBytes = Math.addExact(finalUsedBytes, bin.finalUsedBytes());
                effectiveCapacityBytes = Math.addExact(effectiveCapacityBytes, bin.effectiveCapacity);
                Bin clone = new Bin(bin.existingIndex, bin.initialUsed, bin.remaining, bin.effectiveCapacity);
                clone.items.addAll(bin.items);
                copy.add(clone);
            }
            LogicalDiscPackingScore score = scorePolicy.calculate(new LogicalDiscPackingCandidate(
                    selected.size(), newCount, selected.size() > 1 ? 1 : 0,
                    finalUsedBytes, effectiveCapacityBytes));
            return new Candidate(copy, selected.size(), newCount, residual, score);
        }

        private LogicalDiscPackingPlan toPlan(int blockCount) {
            List<LogicalDiscPackingPlan.Bin> result = bins.stream()
                    .map(bin -> new LogicalDiscPackingPlan.Bin(bin.existingIndex,
                            bin.items.stream().map(Item::index).toList(), bin.remaining))
                    .toList();
            LogicalDiscPackingPlan plan = new LogicalDiscPackingPlan(result);
            plan.validateCoverage(blockCount);
            return plan;
        }

        @Override
        public int compareTo(Candidate other) {
            // compareTo 返回负数表示当前候选更优，便于搜索直接与当前 best 比较。
            int result = other.score.compareTo(score);
            if (result == 0) result = Integer.compare(newCount, other.newCount);
            if (result == 0) result = Integer.compare(discCount, other.discCount);
            return result == 0 ? Long.compare(residual, other.residual) : result;
        }
    }
}
