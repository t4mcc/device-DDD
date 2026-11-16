package org.dxy.domain.service;

/** 装箱评分权重，使用万分比避免浮点权重误差。 */
public record LogicalDiscPackingScoreWeights(int discCountWeight, int utilizationWeight, int crossDiscWeight) {

    public static final int TOTAL_WEIGHT = 10_000;

    public LogicalDiscPackingScoreWeights {
        if (discCountWeight < 0 || utilizationWeight < 0 || crossDiscWeight < 0
                || discCountWeight + utilizationWeight + crossDiscWeight != TOTAL_WEIGHT
                || utilizationWeight <= discCountWeight || utilizationWeight <= crossDiscWeight) {
            throw new IllegalArgumentException("装箱评分权重必须非负且总和为10000");
        }
    }

    public static LogicalDiscPackingScoreWeights defaults() {
        return new LogicalDiscPackingScoreWeights(2_000, 6_500, 1_500);
    }
}
