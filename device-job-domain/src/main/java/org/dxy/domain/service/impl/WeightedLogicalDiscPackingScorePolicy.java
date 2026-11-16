package org.dxy.domain.service.impl;

import org.dxy.domain.service.LogicalDiscPackingCandidate;
import org.dxy.domain.service.LogicalDiscPackingScore;
import org.dxy.domain.service.LogicalDiscPackingScorePolicy;
import org.dxy.domain.service.LogicalDiscPackingScoreWeights;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 使用万分比权重计算当前文件装箱方案总分。 */
public final class WeightedLogicalDiscPackingScorePolicy implements LogicalDiscPackingScorePolicy {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal TOTAL_WEIGHT = BigDecimal.valueOf(LogicalDiscPackingScoreWeights.TOTAL_WEIGHT);
    private final LogicalDiscPackingScoreWeights weights;

    public WeightedLogicalDiscPackingScorePolicy() {
        this(LogicalDiscPackingScoreWeights.defaults());
    }

    public WeightedLogicalDiscPackingScorePolicy(LogicalDiscPackingScoreWeights weights) {
        if (weights == null) {
            throw new IllegalArgumentException("装箱评分权重不能为空");
        }
        this.weights = weights;
    }

    @Override
    public LogicalDiscPackingScore calculate(LogicalDiscPackingCandidate candidate) {
        if (candidate == null) {
            throw new IllegalArgumentException("装箱评分候选不能为空");
        }
        BigDecimal discCountScore = ONE_HUNDRED.divide(
                BigDecimal.valueOf(candidate.participatingDiscCount()), 12, RoundingMode.HALF_UP);
        BigDecimal utilizationScore = BigDecimal.valueOf(candidate.finalUsedBytes())
                .multiply(ONE_HUNDRED)
                .divide(BigDecimal.valueOf(candidate.effectiveCapacityBytes()), 12, RoundingMode.HALF_UP);
        BigDecimal crossDiscScore = ONE_HUNDRED.divide(
                BigDecimal.valueOf(1L + candidate.crossDiscFileCount()), 12, RoundingMode.HALF_UP);
        BigDecimal totalScore = discCountScore.multiply(BigDecimal.valueOf(weights.discCountWeight()))
                .add(utilizationScore.multiply(BigDecimal.valueOf(weights.utilizationWeight())))
                .add(crossDiscScore.multiply(BigDecimal.valueOf(weights.crossDiscWeight())))
                .divide(TOTAL_WEIGHT, 12, RoundingMode.HALF_UP);
        return new LogicalDiscPackingScore(discCountScore, utilizationScore, crossDiscScore, totalScore);
    }
}
