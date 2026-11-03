package org.dxy.domain.service;

/**
 * 移盘执行步骤（领域意图，不是 PLC 指令）。
 * <p>由 {@link DiscMoveDomainService} 在对应方向中直接执行并记录。</p>
 */
public enum MoveStep {

    /** 旋转转筒，使源槽位所在列对准机械手。 */
    ROTATE_TO_SOURCE,

    /** 拉开源盘匣（取出光盘前置）。 */
    OPEN_SOURCE,

    /** 机械手从源槽位抓取光盘。 */
    PICK_DISC,

    PICK_FROM_DRIVE,

    /** 关闭源盘匣（抓盘完成后）。 */
    CLOSE_SOURCE,

    /** 机械手携带光盘移动到目标位置（目标槽位或目标光驱）。 */
    CARRY_TO_TARGET,

    /** 弹出目标光驱抽片（把盘放进光驱的前置）。 */
    EJECT_TRAY,

    /** 机械手把光盘放入目标位置（目标槽位或目标光驱）。 */
    PLACE_DISC,

    /** 收回目标光驱抽片（放盘完成后）。 */
    RETRACT_TRAY,

    /** 旋转转筒，使目标槽位所在列对准机械手。 */
    ROTATE_TO_TARGET,

    /** 拉开目标盘匣（放入光盘前置）。 */
    OPEN_TARGET,

    /** 关闭目标盘匣（放盘完成后）。 */
    CLOSE_TARGET
}
