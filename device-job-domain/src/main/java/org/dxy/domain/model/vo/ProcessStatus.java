package org.dxy.domain.model.vo;


/**
 * 流程实例生命周期状态。
 * <p>与 {@code ProcessInstance.currentState} 区分：currentState 是业务状态机位置，
 * status 是流程执行生命周期（运行/失败/取消/人工/完成）。</p>
 */
public enum ProcessStatus {
    RUNNING,
    FAILED,
    CANCELLED,
    MANUAL_REQUIRED,
    COMPLETED,
    UNKNOWN
}
