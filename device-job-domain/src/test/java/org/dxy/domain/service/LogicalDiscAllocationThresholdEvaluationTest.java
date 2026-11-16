package org.dxy.domain.service;

import org.dxy.domain.service.impl.DefaultLogicalDiscAllocationStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogicalDiscAllocationThresholdEvaluationTest {

    private static final List<Long> WORKLOAD = java.util.Collections.nCopies(17, 8L * 1024 * 1024);
    private static final List<LogicalDiscPackingCapacity> DISCS = List.of(
            new LogicalDiscPackingCapacity(0, 128L * 1024 * 1024, 128L * 1024 * 1024),
            new LogicalDiscPackingCapacity(0, 128L * 1024 * 1024, 128L * 1024 * 1024));
    private static final List<Long> THRESHOLDS = List.of(
            256L * 1024 * 1024, 512L * 1024 * 1024,
            1024L * 1024 * 1024, 2L * 1024 * 1024 * 1024);

    @Test
    void 四组阈值使用相同输入并产生可复现计划() {
        for (long threshold : THRESHOLDS) {
            DefaultLogicalDiscAllocationStrategy strategy = new DefaultLogicalDiscAllocationStrategy(
                    new org.dxy.domain.service.impl.BranchAndBoundLogicalDiscPackingSolver(),
                    new LogicalDiscAllocationThreshold(threshold));
            long started = System.nanoTime();
            LogicalDiscPackingPlan first = strategy.allocate(WORKLOAD, DISCS, 16L * 1024 * 1024);
            long elapsedNanos = System.nanoTime() - started;
            LogicalDiscPackingPlan second = strategy.allocate(WORKLOAD, DISCS, 128L * 1024 * 1024);

            assertTrue(elapsedNanos >= 0);
            assertEquals(first, second);
            first.validateCoverage(WORKLOAD.size());
            long effectiveCapacity = first.bins().stream().mapToLong(bin -> bin.isNewDisc()
                    ? 128L * 1024 * 1024
                    : DISCS.get(bin.existingDiscIndex()).effectiveCapacityBytes()).sum();
            long finalUsed = first.bins().stream().mapToLong(bin -> {
                long initialUsed = bin.isNewDisc() ? 0 : DISCS.get(bin.existingDiscIndex()).usedBytes();
                return initialUsed + (bin.isNewDisc() ? 128L * 1024 * 1024 - bin.remainingBytes()
                        : DISCS.get(bin.existingDiscIndex()).remainingBytes() - bin.remainingBytes());
            }).sum();
            assertTrue(effectiveCapacity > 0);
            assertTrue(finalUsed <= effectiveCapacity);
        }
    }
}
