package org.dxy.cases.process.transfer;

import org.dxy.cases.process.ProcessAction;

/**
 * BURN/SCAN/MIGRATE 共享流程动作。
 */
public enum TransferProcessAction implements ProcessAction {

    ACQUIRE_LOCK,
    BIND_DISC,
    RESERVE_DRIVE,
    ROTATE_SOURCE,
    OPEN_SOURCE,
    PICK_DISC,
    CLOSE_SOURCE,
    CARRY_TO_DRIVE,
    EJECT_TRAY_LOAD,
    PLACE_TO_DRIVE,
    RETRACT_TRAY_LOAD,
    EXECUTE,
    EJECT_TRAY_RETURN,
    PICK_FROM_DRIVE,
    RETRACT_TRAY_RETURN,
    ROTATE_HOME,
    OPEN_HOME,
    CARRY_HOME,
    PLACE_HOME,
    CLOSE_HOME,
    COMPLETE;

    @Override
    public String code() {
        return name();
    }
}
