package org.dxy.type.constant;

/**
 * 回迁聚合状态
 */
public enum MigrateStatus {
    RUNNING,       // 流程进行中
    SUCCEEDED,     // 全部步骤成功完成
    FAILED,        // 中途失败，需人工介入
    CANCELLED      // 用户取消
}
