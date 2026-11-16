package org.dxy.domain.service;

/** 计算和比较装箱方案评分的领域策略。 */
public interface LogicalDiscPackingScorePolicy {

    LogicalDiscPackingScore calculate(LogicalDiscPackingCandidate candidate);
}
