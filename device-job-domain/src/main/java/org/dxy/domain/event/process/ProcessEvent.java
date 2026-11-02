package org.dxy.domain.event.process;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;

/**
 * 流程实例生命周期领域事件。
 * <p>编排型聚合事件：主要服务于可观测性、审计、崩溃恢复和补偿触发，
 * 不直接驱动其他业务聚合。</p>
 */
public sealed interface ProcessEvent extends DomainEvent {

    /**
     * 流程启动。
     *
     * @param processId     流程实例ID
     * @param definitionKey 流程定义标识
     * @param initialState  初始业务状态
     */
    @Builder
    record Started(Long processId, String definitionKey, String initialState) implements ProcessEvent {
    }

    /**
     * 状态机推进。
     *
     * @param processId 流程实例ID
     * @param fromState 原状态
     * @param toState   新状态
     */
    @Builder
    record StateTransitioned(Long processId, String fromState, String toState) implements ProcessEvent {
    }

    /**
     * 外部动作已派发，执行结果未知。
     * <p>对应 {@code inFlightAction} 被置为非空，用于崩溃恢复判断。</p>
     *
     * @param processId 流程实例ID
     * @param action    已派发的动作
     */
    @Builder
    record ActionDispatched(Long processId, String action) implements ProcessEvent {
    }

    /**
     * 在途动作已完成并确认结果。
     *
     * @param processId 流程实例ID
     * @param action    完成的动作
     * @param result    动作结果
     */
    @Builder
    record ActionCompleted(Long processId, String action, String result) implements ProcessEvent {
    }

    /**
     * 可重试动作达到最大重试次数，需要补偿或转人工。
     *
     * @param processId  流程实例ID
     * @param action     失败的动作
     * @param retryCount 已重试次数
     */
    @Builder
    record RetryExhausted(Long processId, String action, int retryCount) implements ProcessEvent {
    }

    /**
     * 已请求取消；若存在在途动作，将在动作边界生效。
     *
     * @param processId 流程实例ID
     * @param reason    取消原因
     */
    @Builder
    record CancelRequested(Long processId, String reason) implements ProcessEvent {
    }

    /**
     * 进入补偿/回滚阶段。
     *
     * @param processId 流程实例ID
     * @param reason    补偿原因
     */
    @Builder
    record CompensationStarted(Long processId, String reason) implements ProcessEvent {
    }

    /**
     * 流程无法自动推进，需要人工介入。
     * <p>典型场景：崩溃恢复发现在途动作、未知流程定义、完成流程失败。</p>
     *
     * @param processId 流程实例ID
     * @param reason    转人工原因
     */
    @Builder
    record ManualInterventionRequired(Long processId, String reason) implements ProcessEvent {
    }

    /**
     * 流程截止时间超时，由 watchdog 触发并转人工。
     *
     * @param processId 流程实例ID
     * @param reason    超时原因
     */
    @Builder
    record DeadlineExceeded(Long processId, String reason) implements ProcessEvent {
    }

    /**
     * 流程成功完成。
     *
     * @param processId 流程实例ID
     */
    @Builder
    record Completed(Long processId) implements ProcessEvent {
    }

    /**
     * 流程失败结束。
     *
     * @param processId 流程实例ID
     * @param errorCode 错误码
     * @param reason    失败原因
     */
    @Builder
    record Failed(Long processId, String errorCode, String reason) implements ProcessEvent {
    }

    /**
     * 流程取消结束。
     *
     * @param processId 流程实例ID
     * @param reason    取消原因
     */
    @Builder
    record Cancelled(Long processId, String reason) implements ProcessEvent {
    }
}
