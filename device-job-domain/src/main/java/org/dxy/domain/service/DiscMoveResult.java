package org.dxy.domain.service;

import org.dxy.domain.event.DomainEvent;

import java.util.List;

/** 一次移盘的执行结果：成功/失败、步骤、事件与错误信息。 */
public record DiscMoveResult(
        boolean success,
        List<MoveStep> completedSteps,
        MoveStep failedStep,
        List<DomainEvent> events,
        String errorCode,
        String message
) {
}
