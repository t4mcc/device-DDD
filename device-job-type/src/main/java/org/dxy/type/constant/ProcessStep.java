package org.dxy.type.constant;

/**
 * @ description: 流程步骤
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public enum ProcessStep {
    WAITING_MOVE,   // 等待移盘
    MOVING,         // 移盘中
    BURNING,        // 刻录中
    RETURNING,      // 还盘中
    FINISHED        // 已完成
}