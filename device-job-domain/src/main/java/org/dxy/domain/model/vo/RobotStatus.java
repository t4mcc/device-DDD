package org.dxy.domain.model.vo;

/**
 * 机械手状态（规则1单盘限制 / 规则3串行）。
 */
public enum RobotStatus {
    /** 空闲 */
    IDLE,
    /** 移动中 */
    MOVING,
    /** 抓盘中 */
    PICKING,
    /** 放盘中 */
    PLACING,
    /** 携带移动中 */
    CARRYING,
    /** 故障 */
    FAULT
}
