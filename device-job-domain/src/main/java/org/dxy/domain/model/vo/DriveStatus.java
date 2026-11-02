package org.dxy.domain.model.vo;

/**
 * 光驱状态（事件风暴 Drive.status）。
 */
public enum DriveStatus {
    /** 空闲（可接新任务） */
    IDLE,
    /** 忙碌（读写中） */
    BUSY,
    /** 故障 */
    FAULT,
    /** 离线 */
    OFFLINE
}
