package org.dxy.domain.model.vo;

/**
 * 任务生命周期状态（事件风暴 Task.status）。
 */
public enum TaskStatus {
    /** 待调度 */
    PENDING,
    /** 执行中 */
    RUNNING,
    /** 成功 */
    SUCCESS,
    /** 失败 */
    FAILED,
    /** 已取消 */
    CANCELLED
}
