package org.dxy.domain.service;

import org.dxy.domain.exception.AllocationCapacityException;
import org.dxy.domain.exception.AllocationSearchBudgetExceededException;
import org.dxy.domain.service.impl.WeightedLogicalDiscPackingScorePolicy;
import org.dxy.domain.service.impl.BranchAndBoundLogicalDiscPackingSolver;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LogicalDiscPackingSolverTest {

    private final LogicalDiscPackingSolver solver = new BranchAndBoundLogicalDiscPackingSolver();

    @Test
    void 高利用率跨盘方案可以胜过低利用率单盘方案() {
        LogicalDiscPackingPlan plan = solver.solve(
                List.of(8L, 1L), List.of(
                        new LogicalDiscPackingCapacity(0L, 20L, 20L),
                        new LogicalDiscPackingCapacity(19L, 1L, 20L)), 20L);

        assertEquals(2, plan.bins().size());
        assertEquals(0, plan.bins().stream().filter(LogicalDiscPackingPlan.Bin::isNewDisc).count());
    }

    @Test
    void 新盘数量相同时使用更高利用率方案() {
        LogicalDiscPackingPlan plan = solver.solve(
                List.of(8L, 1L), List.of(
                        new LogicalDiscPackingCapacity(0L, 20L, 20L),
                        new LogicalDiscPackingCapacity(19L, 1L, 20L)), 20L);

        assertEquals(2, plan.bins().size());
        assertEquals(0, plan.bins().stream().filter(LogicalDiscPackingPlan.Bin::isNewDisc).count());
    }

    @Test
    void 权重敏感性测试保持确定性且支持高利用率配置() {
        List<LogicalDiscPackingCapacity> discs = List.of(
                new LogicalDiscPackingCapacity(0L, 20L, 20L),
                new LogicalDiscPackingCapacity(19L, 1L, 20L));
        List<Long> blocks = List.of(8L, 1L);
        LogicalDiscPackingSolver standard = new BranchAndBoundLogicalDiscPackingSolver();
        LogicalDiscPackingSolver utilizationFocused = new BranchAndBoundLogicalDiscPackingSolver(
                10_000, new WeightedLogicalDiscPackingScorePolicy(
                new LogicalDiscPackingScoreWeights(2_000, 6_500, 1_500)));

        LogicalDiscPackingPlan standardFirst = standard.solve(blocks, discs, 20L);
        LogicalDiscPackingPlan standardSecond = standard.solve(blocks, discs, 20L);
        LogicalDiscPackingPlan focused = utilizationFocused.solve(blocks, discs, 20L);

        assertEquals(standardFirst, standardSecond);
        assertEquals(standardFirst, focused);
    }

    @Test
    void 大量小块和接近8MB的块都按不可拆分块分配() {
        List<Long> blocks = List.of(8L * 1024 * 1024 - 1, 8L * 1024 * 1024 - 1,
                100L, 100L, 100L, 100L, 100L, 100L);
        LogicalDiscPackingPlan plan = solver.solve(blocks, List.of(
                new LogicalDiscPackingCapacity(0L, 16L * 1024 * 1024, 16L * 1024 * 1024)),
                16L * 1024 * 1024);

        plan.validateCoverage(blocks.size());
        assertEquals(blocks.size(), plan.bins().stream().mapToInt(bin -> bin.blockIndexes().size()).sum());
    }

    @Test
    void 不均匀已有容量和混合块大小可以稳定求解() {
        List<Long> blocks = List.of(7L, 6L, 5L, 4L, 3L, 2L, 1L);
        List<LogicalDiscPackingCapacity> discs = List.of(
                new LogicalDiscPackingCapacity(12L, 8L, 20L),
                new LogicalDiscPackingCapacity(1L, 4L, 5L));

        LogicalDiscPackingPlan first = solver.solve(blocks, discs, 20L);
        LogicalDiscPackingPlan second = solver.solve(blocks, discs, 20L);

        assertEquals(first, second);
        first.validateCoverage(blocks.size());
    }

    @Test
    void 单块超过新盘容量返回容量异常() {
        assertThrows(AllocationCapacityException.class,
                () -> solver.solve(List.of(21L), List.<LogicalDiscPackingCapacity>of(), 20L));
    }

    @Test
    void 计划必须覆盖全部块且不能重复() {
        assertThrows(IllegalArgumentException.class, () ->
                new LogicalDiscPackingPlan(List.of(
                        new LogicalDiscPackingPlan.Bin(0, List.of(0), 10),
                        new LogicalDiscPackingPlan.Bin(-1, List.of(0), 10))));
    }

    @Test
    void 超过搜索预算返回独立异常() {
        LogicalDiscPackingSolver bounded = new BranchAndBoundLogicalDiscPackingSolver(1);

        assertThrows(AllocationSearchBudgetExceededException.class,
                () -> bounded.solve(List.of(6L, 6L, 6L), List.<LogicalDiscPackingCapacity>of(), 10L));
    }
}
