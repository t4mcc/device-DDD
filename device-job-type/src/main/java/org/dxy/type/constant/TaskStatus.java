package org.dxy.type.constant;

/**
 * 任务整体状态
 */
public enum TaskStatus {
    INIT,           // 初始化
    READY,          // 已准备好资源
    RUNNING,        // 执行中（统一运行态）
    COMPLETED,      // 成功完成
    FAILED          // 任意阶段失败
}
