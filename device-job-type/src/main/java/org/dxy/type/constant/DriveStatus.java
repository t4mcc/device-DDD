package org.dxy.type.constant;

public enum DriveStatus {
    /**
     * 空闲（可调度）
     */
    IDLE,

    /**
     * 已分配任务（锁住）
     */
    BUSY,

    /**
     * 执行中（刻录中）
     */
    RUNNING,

    /**
     * 异常
     */
    ERROR,

    /**
     * 离线
     */
    OFFLINE
}
