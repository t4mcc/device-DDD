package org.dxy.type.constant;

/**
 * Process Manager 流程实例状态
 */
public enum ProcessStatus {
    RUNNING,      // 流程执行中
    SUCCEEDED,    // 流程成功完成
    FAILED,       // 流程失败
    COMPENSATED   // 已执行补偿
}
