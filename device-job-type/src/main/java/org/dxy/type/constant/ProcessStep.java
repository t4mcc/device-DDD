package org.dxy.type.constant;

/**
 * @ description: 流程步骤（Process Manager 流程实例的步骤定义）
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public enum ProcessStep {
    MOVING,         // 移盘中
    BURNING,        // 刻录中
    CLEANING,       // 清理中（CLEANUP 类型）
    RETURNING,      // 还盘中
    FINISHED        // 已完成
}
