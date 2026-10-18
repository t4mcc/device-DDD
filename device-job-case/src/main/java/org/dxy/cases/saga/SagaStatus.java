package org.dxy.cases.saga;

/** Saga 生命周期状态（持久化到 saga_state，用于重启恢复）。 */
public enum SagaStatus {
    RUNNING,
    COMPENSATING,
    FAILED,
    MANUAL_REQUIRED,
    COMPLETED
}
