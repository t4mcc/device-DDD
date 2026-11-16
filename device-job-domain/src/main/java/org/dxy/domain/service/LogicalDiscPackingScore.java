package org.dxy.domain.service;

import java.math.BigDecimal;

/** 装箱候选的确定性评分结果，分数越高越优。 */
public record LogicalDiscPackingScore(
        BigDecimal discCountScore,
        BigDecimal utilizationScore,
        BigDecimal crossDiscScore,
        BigDecimal totalScore
) implements Comparable<LogicalDiscPackingScore> {
    @Override
    public int compareTo(LogicalDiscPackingScore other) {
        return totalScore.compareTo(other.totalScore);
    }
}
