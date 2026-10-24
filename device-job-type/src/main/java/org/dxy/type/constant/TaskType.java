package org.dxy.type.constant;

/**
 * 任务类型。
 */
public enum TaskType {
    /** 刻录任务 */
    BURN,
    /** 扫描任务 */
    SCAN,
    /** 回迁任务 */
    MIGRATE,
    /** 单纯移动任务 */
    MOVE,
    /** 拉开盘匣 */
    OPEN_MAGAZINE,
    /** 关闭盘匣 */
    CLOSE_MAGAZINE,
    /** 机械手取盘 */
    PICK_DISC,
    /** 机械手放盘 */
    PLACE_DISC,
    /** 弹出光驱抽片 */
    EJECT_TRAY,
    /** 收回光驱抽片 */
    RETRACT_TRAY
}
