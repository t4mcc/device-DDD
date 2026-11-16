package org.dxy.domain.service;

import org.dxy.domain.service.impl.WeightedLogicalDiscPackingScorePolicy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LogicalDiscPackingScorePolicyTest {

    private final LogicalDiscPackingScorePolicy policy = new WeightedLogicalDiscPackingScorePolicy();

    @Test
    void 默认权重下高利用率跨盘方案胜过低利用率单盘方案() {
        LogicalDiscPackingScore a = policy.calculate(new LogicalDiscPackingCandidate(0, 1, 40, 100));
        LogicalDiscPackingScore b = policy.calculate(new LogicalDiscPackingCandidate(0, 2, 200, 200));

        assertEquals(new BigDecimal("64.000000000000"), a.totalScore());
        assertEquals(new BigDecimal("92.500000000000"), b.totalScore());
        assertEquals(1, b.compareTo(a));
    }

    @Test
    void 权重必须合计一万() {
        assertThrows(IllegalArgumentException.class,
                () -> new LogicalDiscPackingScoreWeights(2_500, 6_000, 1_000));
    }

    @Test
    void 容量快照必须一致() {
        assertThrows(IllegalArgumentException.class,
                () -> new LogicalDiscPackingCapacity(12, 7, 20));
    }

    @Test
    void 自定义权重可改变方案比较() {
        LogicalDiscPackingScorePolicy utilizationFocused = new WeightedLogicalDiscPackingScorePolicy(
                new LogicalDiscPackingScoreWeights(2_000, 6_500, 1_500));
        LogicalDiscPackingScore score = utilizationFocused.calculate(
                new LogicalDiscPackingCandidate(0, 2, 200, 200));

        assertEquals(new BigDecimal("92.500000000000"), score.totalScore());
    }

    @Test
    void 利用率使用分配后的最终占用容量() {
        LogicalDiscPackingScore score = policy.calculate(
                new LogicalDiscPackingCandidate(0, 2, 28, 40));

        assertEquals(new BigDecimal("70.000000000000"), score.utilizationScore());
    }

    @Test
    void 新盘成本和文件跨盘程度是两个独立指标() {
        LogicalDiscPackingScore score = policy.calculate(
                new LogicalDiscPackingCandidate(0, 2, 40, 40));

        assertEquals(new BigDecimal("100.000000000000"), score.newDiscScore());
        assertEquals(new BigDecimal("50.000000000000"), score.crossDiscScore());
    }

    @Test
    void 三组默认候选权重都能稳定计算() {
        LogicalDiscPackingCandidate candidate = new LogicalDiscPackingCandidate(1, 2, 28, 40);
        LogicalDiscPackingScore score20 = new WeightedLogicalDiscPackingScorePolicy(
                new LogicalDiscPackingScoreWeights(2_000, 6_500, 1_500)).calculate(candidate);
        LogicalDiscPackingScore score25 = policy.calculate(candidate);
        LogicalDiscPackingScore score30 = new WeightedLogicalDiscPackingScorePolicy(
                new LogicalDiscPackingScoreWeights(3_000, 5_500, 1_500)).calculate(candidate);

        assertEquals(new BigDecimal("63.000000000000"), score20.totalScore());
        assertEquals(new BigDecimal("62.000000000000"), score25.totalScore());
        assertEquals(new BigDecimal("61.000000000000"), score30.totalScore());
    }
}
