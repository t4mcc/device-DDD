package org.dxy.type.constant;

/**
 * 机械手状态（规则1单盘限制 / 规则3串行）。
 */
public enum RobotStatus {
    IDLE,
    MOVING,
    PICKING,
    PLACING,
    CARRYING,
    FAULT
}
