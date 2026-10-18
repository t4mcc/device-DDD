package org.dxy.domain.service;

/**
 * 移盘计划的抽象步骤（领域意图，不是 PLC 指令）。
 * <p>由 {@link DiscMovePlanner} 规划，应用层负责逐步执行。</p>
 */
public enum MoveStep {
    ROTATE_TO_SOURCE,
    OPEN_SOURCE,
    PICK_DISC,
    CLOSE_SOURCE,
    CARRY_TO_TARGET,
    EJECT_TRAY,
    PLACE_DISC,
    RETRACT_TRAY,
    ROTATE_TO_TARGET,
    OPEN_TARGET,
    CLOSE_TARGET
}
