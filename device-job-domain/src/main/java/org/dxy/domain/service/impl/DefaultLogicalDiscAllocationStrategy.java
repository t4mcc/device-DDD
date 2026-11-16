package org.dxy.domain.service.impl;

import org.dxy.domain.exception.AllocationCapacityException;
import org.dxy.domain.service.LogicalDiscAllocationStrategy;
import org.dxy.domain.service.LogicalDiscAllocationThreshold;
import org.dxy.domain.service.LogicalDiscPackingCapacity;
import org.dxy.domain.service.LogicalDiscPackingPlan;
import org.dxy.domain.service.LogicalDiscPackingSolver;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 默认两阶段逻辑盘分配策略。 */
public final class DefaultLogicalDiscAllocationStrategy implements LogicalDiscAllocationStrategy {

    private final LogicalDiscPackingSolver packingSolver;
    private final LogicalDiscAllocationThreshold threshold;

    public DefaultLogicalDiscAllocationStrategy(LogicalDiscPackingSolver packingSolver) {
        this(packingSolver, LogicalDiscAllocationThreshold.defaults());
    }

    public DefaultLogicalDiscAllocationStrategy(LogicalDiscPackingSolver packingSolver,
                                                LogicalDiscAllocationThreshold threshold) {
        if (packingSolver == null || threshold == null) {
            throw new IllegalArgumentException("分配策略依赖不能为空");
        }
        this.packingSolver = packingSolver;
        this.threshold = threshold;
    }

    @Override
    public LogicalDiscPackingPlan allocate(List<Long> blockSizes,
                                          List<LogicalDiscPackingCapacity> existingDiscs,
                                          long newDiscCapacityBytes) {
        validate(blockSizes, existingDiscs, newDiscCapacityBytes);
        long totalBytes = blockSizes.stream().mapToLong(Long::longValue).reduce(0L, Math::addExact);

        int singleDiscIndex = bestSingleDisc(blockSizes, existingDiscs, totalBytes);
        if (singleDiscIndex >= 0) {
            LogicalDiscPackingCapacity disc = existingDiscs.get(singleDiscIndex);
            return planForSingleDisc(blockSizes, disc.remainingBytes() - totalBytes, singleDiscIndex);
        }

        if (totalBytes < threshold.bytes()) {
            return greedyPlan(blockSizes, existingDiscs, newDiscCapacityBytes);
        }
        return packingSolver.solve(blockSizes, existingDiscs, newDiscCapacityBytes);
    }

    private int bestSingleDisc(List<Long> blockSizes, List<LogicalDiscPackingCapacity> discs, long totalBytes) {
        int bestIndex = -1;
        for (int i = 0; i < discs.size(); i++) {
            LogicalDiscPackingCapacity disc = discs.get(i);
            if (totalBytes > disc.remainingBytes()) {
                continue;
            }
            if (bestIndex < 0 || compareProjectedUtilization(disc, discs.get(bestIndex), totalBytes) > 0) {
                bestIndex = i;
            }
        }
        return bestIndex;
    }

    private int compareProjectedUtilization(LogicalDiscPackingCapacity left,
                                            LogicalDiscPackingCapacity right,
                                            long additionalBytes) {
        long leftFinal = Math.addExact(left.usedBytes(), additionalBytes);
        long rightFinal = Math.addExact(right.usedBytes(), additionalBytes);
        return java.math.BigInteger.valueOf(leftFinal).multiply(java.math.BigInteger.valueOf(right.effectiveCapacityBytes()))
                .compareTo(java.math.BigInteger.valueOf(rightFinal)
                        .multiply(java.math.BigInteger.valueOf(left.effectiveCapacityBytes())));
    }

    private LogicalDiscPackingPlan planForSingleDisc(List<Long> blockSizes, long remainingAfter, int discIndex) {
        return new LogicalDiscPackingPlan(List.of(new LogicalDiscPackingPlan.Bin(
                discIndex, indexes(blockSizes.size()), remainingAfter)));
    }

    private LogicalDiscPackingPlan greedyPlan(List<Long> blockSizes,
                                              List<LogicalDiscPackingCapacity> existingDiscs,
                                              long newDiscCapacityBytes) {
        // 保留上游 FileBlock 顺序；块不可因求解便利被重新排序。
        List<Integer> order = indexes(blockSizes.size());

        List<MutableBin> bins = new ArrayList<>();
        for (int i = 0; i < existingDiscs.size(); i++) {
            bins.add(new MutableBin(i, existingDiscs.get(i).remainingBytes()));
        }
        for (int index : order) {
            long size = blockSizes.get(index);
            MutableBin selected = bins.stream()
                    .filter(bin -> bin.remaining >= size)
                    .min(Comparator.comparingLong((MutableBin bin) -> bin.remaining - size)
                            .thenComparingInt(bin -> bin.discIndex < 0 ? Integer.MAX_VALUE : bin.discIndex))
                    .orElse(null);
            if (selected == null) {
                if (size > newDiscCapacityBytes) {
                    throw new AllocationCapacityException("单个文件块超过新逻辑盘容量: " + size);
                }
                selected = new MutableBin(-1, newDiscCapacityBytes);
                bins.add(selected);
            }
            selected.remaining -= size;
            selected.blockIndexes.add(index);
        }
        List<LogicalDiscPackingPlan.Bin> result = bins.stream().filter(bin -> !bin.blockIndexes.isEmpty())
                .map(bin -> new LogicalDiscPackingPlan.Bin(bin.discIndex, bin.blockIndexes, bin.remaining)).toList();
        LogicalDiscPackingPlan plan = new LogicalDiscPackingPlan(result);
        plan.validateCoverage(blockSizes.size());
        return plan;
    }

    private static List<Integer> indexes(int size) {
        List<Integer> indexes = new ArrayList<>(size);
        for (int i = 0; i < size; i++) indexes.add(i);
        return indexes;
    }

    private static void validate(List<Long> blockSizes, List<LogicalDiscPackingCapacity> discs, long newCapacity) {
        if (blockSizes == null || blockSizes.isEmpty() || discs == null || newCapacity <= 0) {
            throw new IllegalArgumentException("分配输入无效");
        }
        for (Long size : blockSizes) {
            if (size == null || size <= 0) throw new IllegalArgumentException("文件块分配容量必须大于0");
        }
        for (LogicalDiscPackingCapacity disc : discs) {
            if (disc == null) throw new IllegalArgumentException("逻辑盘容量快照不能为空");
        }
    }

    private static final class MutableBin {
        private final int discIndex;
        private long remaining;
        private final List<Integer> blockIndexes = new ArrayList<>();

        private MutableBin(int discIndex, long remaining) {
            this.discIndex = discIndex;
            this.remaining = remaining;
        }
    }
}
