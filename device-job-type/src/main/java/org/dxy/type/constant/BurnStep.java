package org.dxy.type.constant;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/16 22:35
 */
public enum BurnStep {
    INIT,             // 初始化
    DISC_LOADED,      // 光盘加载完成（放入驱动器）
    BURN_PREPARE,     // 刻录准备
    BURN_START,       // 开始刻录
    BURN_WRITE,       // 写入数据
    BURN_VERIFY,      // 校验刻录结果
    BURN_COMPLETED,   // 刻录完成
    BURN_FAILED,      // 刻录失败
    DISC_RETURNING,   // 光盘还盘中
    DISC_RETURNED     // 光盘已还盘成功
}
