package org.dxy.cases.process.move;

import org.dxy.cases.process.ProcessAction;

/**
 * MOVE（装盘）流程动作。
 */
public enum MoveProcessAction implements ProcessAction {

    ACQUIRE_LOCK,
    BIND_DISC,
    ROTATE_TO_SOURCE,
    OPEN_SOURCE,
    PICK_DISC,
    CLOSE_SOURCE,
    CARRY_TO_TARGET,
    EJECT_TRAY,
    PLACE_DISC,
    RETRACT_TRAY,
    COMPLETE;

    @Override
    public String code() {
        return name();
    }
}
