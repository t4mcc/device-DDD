package org.dxy.type.constant;

/**
 * 机械手状态枚举
 * 表示机械手在设备中的运行状态
 */
public enum RobotStatus {

    /** 空闲状态，可执行新任务 */
    IDLE,

    ASSIGNED,   // 已分配任务

    /** 忙碌状态，正在执行任务 */
    BUSY,

    /** 故障状态，无法执行任务 */
    ERROR,

    /** 维护状态，人工维护中 */
    MAINTENANCE;
}