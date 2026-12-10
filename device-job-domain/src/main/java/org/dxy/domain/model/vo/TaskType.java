package org.dxy.domain.model.vo;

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
    /** 初始化盘匣槽位 */
    INITIALIZE_SLOT,
    /** 机械手取盘 */
    PICK_DISC,
    /** 机械手放盘 */
    PLACE_DISC,
    /** 弹出光驱抽片 */
    EJECT_TRAY,
    /** 收回光驱抽片 */
    RETRACT_TRAY,
    /** 转筒旋转 */
    ROTATE_DRUM,
    /** 转筒归位 */
    HOME_DRUM,
    /** 机械手移动 */
    MOVE_ROBOT_ARM,
    /** 机械手归位 */
    HOME_ROBOT_ARM,
    /** 清除机械手故障 */
    CLEAR_ROBOT_FAULT,
    /** 清除光驱故障 */
    CLEAR_DRIVE_FAULT,
    /** 清理对象存储文件 */
    CLEAN
}
