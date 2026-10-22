package org.dxy.cases.process;

/**
 * 流程实例生命周期状态。
 * <p>与 {@link ProcessInstance#getCurrentState()} 区分：currentState 是业务状态机位置，
 * status 是流程执行生命周期（运行/补偿中/失败/取消/人工/完成）。</p>
 */
public enum ProcessStatus {
    RUNNING,
    COMPENSATING,
    FAILED,
    CANCELLED,
    MANUAL_REQUIRED,
    COMPLETED
}
