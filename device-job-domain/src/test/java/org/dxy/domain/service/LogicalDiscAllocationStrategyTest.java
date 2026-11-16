package org.dxy.domain.service;

import org.dxy.domain.exception.AllocationCapacityException;
import org.dxy.domain.service.impl.DefaultLogicalDiscAllocationStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LogicalDiscAllocationStrategyTest {

    @Test
    void 两个小块独立对齐后可走单盘快速路径() {
        RecordingSolver solver = new RecordingSolver();
        DefaultLogicalDiscAllocationStrategy strategy = new DefaultLogicalDiscAllocationStrategy(
                solver, new LogicalDiscAllocationThreshold(128 * 1024));

        LogicalDiscPackingPlan plan = strategy.allocate(List.of(64 * 1024L, 64 * 1024L),
                List.of(new LogicalDiscPackingCapacity(0, 128 * 1024, 128 * 1024)), 128 * 1024);

        assertEquals(List.of(0, 1), plan.bins().get(0).blockIndexes());
        assertEquals(0, solver.calls);
    }

    @Test
    void 单盘候选选择放置后利用率最高者() {
        DefaultLogicalDiscAllocationStrategy strategy = strategy(new RecordingSolver(), 1_000);

        LogicalDiscPackingPlan plan = strategy.allocate(List.of(8L), List.of(
                new LogicalDiscPackingCapacity(10, 10, 20),
                new LogicalDiscPackingCapacity(15, 10, 25)), 20);

        assertEquals(1, plan.bins().get(0).existingDiscIndex());
    }

    @Test
    void 小文件无单盘可容纳时按贪心复用已有盘且不调用求解器() {
        RecordingSolver solver = new RecordingSolver();
        DefaultLogicalDiscAllocationStrategy strategy = strategy(solver, 100);

        LogicalDiscPackingPlan plan = strategy.allocate(List.of(7L, 6L, 4L), List.of(
                new LogicalDiscPackingCapacity(0, 8, 8),
                new LogicalDiscPackingCapacity(0, 10, 10)), 10);

        assertEquals(2, plan.bins().size());
        assertEquals(0, solver.calls);
        plan.validateCoverage(3);
    }

    @Test
    void 大文件无单盘可容纳时调用加权求解器() {
        RecordingSolver solver = new RecordingSolver();
        DefaultLogicalDiscAllocationStrategy strategy = strategy(solver, 10);

        strategy.allocate(List.of(7L, 6L), List.of(
                new LogicalDiscPackingCapacity(0, 8, 8)), 10);

        assertEquals(1, solver.calls);
    }

    @Test
    void 新盘容量不足时拒绝贪心计划() {
        DefaultLogicalDiscAllocationStrategy strategy = strategy(new RecordingSolver(), 100);

        assertThrows(AllocationCapacityException.class, () -> strategy.allocate(List.of(11L), List.of(), 10));
    }

    @Test
    void 阈值等于边界时走大文件策略() {
        RecordingSolver solver = new RecordingSolver();
        DefaultLogicalDiscAllocationStrategy strategy = strategy(solver, 10);

        strategy.allocate(List.of(6L, 4L), List.of(), 10);

        assertEquals(1, solver.calls);
    }

    @Test
    void 阈值上下边界分别走贪心和评分求解() {
        RecordingSolver solver = new RecordingSolver();
        DefaultLogicalDiscAllocationStrategy below = strategy(solver, 10);
        DefaultLogicalDiscAllocationStrategy above = strategy(solver, 10);

        below.allocate(List.of(9L), List.of(), 10);
        assertEquals(0, solver.calls);
        above.allocate(List.of(11L), List.of(), 20);
        assertEquals(1, solver.calls);
    }

    @Test
    void 贪心先消耗多个已有盘再为剩余块创建新盘() {
        DefaultLogicalDiscAllocationStrategy strategy = strategy(new RecordingSolver(), 100);

        LogicalDiscPackingPlan plan = strategy.allocate(List.of(7L, 6L, 4L), List.of(
                new LogicalDiscPackingCapacity(0, 6, 6),
                new LogicalDiscPackingCapacity(0, 4, 4)), 10);

        assertEquals(3, plan.bins().size());
        assertEquals(1, plan.bins().stream().filter(LogicalDiscPackingPlan.Bin::isNewDisc).count());
        plan.validateCoverage(3);
    }

    @Test
    void 相同输入重复分配得到相同贪心计划() {
        DefaultLogicalDiscAllocationStrategy strategy = strategy(new RecordingSolver(), 100);
        List<LogicalDiscPackingCapacity> discs = List.of(
                new LogicalDiscPackingCapacity(0, 6, 6),
                new LogicalDiscPackingCapacity(0, 6, 6));

        LogicalDiscPackingPlan first = strategy.allocate(List.of(4L, 3L), discs, 10);
        LogicalDiscPackingPlan second = strategy.allocate(List.of(4L, 3L), discs, 10);

        assertEquals(first, second);
        assertEquals(0, first.bins().get(0).existingDiscIndex());
    }

    private static DefaultLogicalDiscAllocationStrategy strategy(RecordingSolver solver, long threshold) {
        return new DefaultLogicalDiscAllocationStrategy(solver, new LogicalDiscAllocationThreshold(threshold));
    }

    private static final class RecordingSolver implements LogicalDiscPackingSolver {
        private int calls;

        @Override
        public LogicalDiscPackingPlan solve(List<Long> blockSizes,
                                            List<LogicalDiscPackingCapacity> existingDiscs,
                                            long newDiscCapacityBytes) {
            calls++;
            return new LogicalDiscPackingPlan(List.of(
                    new LogicalDiscPackingPlan.Bin(-1, java.util.stream.IntStream.range(0, blockSizes.size())
                            .boxed().toList(), newDiscCapacityBytes)));
        }
    }
}
