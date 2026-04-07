package org.dxy.type.constant;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 10:50
 */
public enum TaskStatus {
    INIT,           // 初始化
    READY,          // 已准备好资源
    MOVING_DISC,    // 移盘中
    DISC_READY,     // 已入驱动器
    BURNING,        // 刻录中
    COMPLETED,      // 完成
    FAILED          // 任意阶段失败（统一收口）
}
