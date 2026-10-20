package org.dxy.type.constant;

/**
 * 失败类型（错误码）。
 */
public enum FailType {
    /** 光盘不存在 */
    DISC_NOT_FOUND,
    /** 光盘不可用（不在库/已被占用） */
    DISC_NOT_AVAILABLE,
    /** 光驱不存在 */
    DRIVE_NOT_FOUND,
    /** 光驱非空闲 */
    DRIVE_NOT_IDLE,
    /** 设备离线 */
    DEVICE_OFFLINE,
    /** 移盘失败 */
    MOVE_FAILED,
    /** 刻录失败 */
    BURN_FAILED,
    /** 扫描失败 */
    SCAN_FAILED,
    /** 回迁失败 */
    MIGRATE_FAILED,
    /** 归还失败 */
    RETURN_FAILED,
    /** 超时 */
    TIMEOUT,
    /** 资源分配失败 */
    ALLOCATION_FAILED
}
