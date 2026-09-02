package org.dxy.type.constant;

/**
 * 移动操作状态
 */
public enum MoveStatus {
    RUNNING,       // 操作进行中
    SUCCEEDED,     // 操作成功完成
    FAILED,        // 操作失败
    CANCELLED      // 用户取消
}
