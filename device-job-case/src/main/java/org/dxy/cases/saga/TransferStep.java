package org.dxy.cases.saga;

/**
 * 流程步骤（应用层编排粒度，非领域概念）。
 * Saga 依据 (当前步骤 + 收到的事件) 决定下一步。
 */
public enum TransferStep {
    PREPARE,
    LOCK,
    BIND,
    RESERVE,
    ROTATE_SRC,
    OPEN_SRC,
    PICK_SRC,
    CLOSE_SRC,
    CARRY_TO_DRIVE,
    EJECT_LOAD,
    PLACE_DRIVE,
    RETRACT_LOAD,
    EXECUTE,
    EJECT_RETURN,
    PICK_RETURN,
    RETRACT_RETURN,
    ROTATE_HOME,
    OPEN_HOME,
    CARRY_HOME,
    PLACE_HOME,
    CLOSE_HOME,
    DONE
}
