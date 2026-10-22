package org.dxy.cases.process.transfer;

import org.dxy.cases.process.ProcessState;

/**
 * BURN/SCAN/MIGRATE 共享流程状态：装载 → 执行 → 归还。
 */
public enum TransferProcessState implements ProcessState {

    CREATED,
    LOCKED,
    BOUND,
    RESERVED,
    SOURCE_ROTATED,
    SOURCE_OPENED,
    SOURCE_PICKED,
    SOURCE_CLOSED,
    CARRIED_TO_DRIVE,
    LOAD_TRAY_EJECTED,
    LOAD_PLACED,
    LOAD_TRAY_RETRACTED,
    EXECUTED,
    RETURN_TRAY_EJECTED,
    RETURN_PICKED,
    RETURN_TRAY_RETRACTED,
    HOME_ROTATED,
    HOME_OPENED,
    HOME_CARRIED,
    HOME_PLACED,
    HOME_CLOSED,
    COMPLETED;

    @Override
    public String code() {
        return name();
    }
}
