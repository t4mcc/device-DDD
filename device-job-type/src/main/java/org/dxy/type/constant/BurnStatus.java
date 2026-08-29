package org.dxy.type.constant;

/**
 * 刻录聚合状态
 */
public enum BurnStatus {
    RUNNING,   // 流程进行中
    SUCCEEDED,     // 全部步骤成功完成
    FAILED,        // 中途失败，需人工介入
    CANCELLED,     // 用户取消
    DISC_DAMAGED   // 盘片报废
}
