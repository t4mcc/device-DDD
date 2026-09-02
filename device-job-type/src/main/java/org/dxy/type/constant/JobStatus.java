package org.dxy.type.constant;

/**
 * 运输任务状态
 */
public enum JobStatus {
    CREATED,     // 已创建，待选择业务意图
    PENDING,     // 重试等待中
    EXECUTING,   // 正在执行
    COMPLETED,   // 已完成
    FAILED,      // 执行失败
    CANCELLED    // 已取消
}
