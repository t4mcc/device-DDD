package org.dxy.cases.process.burn;

import org.dxy.cases.process.ProcessState;

/** BURN 流程状态：装载 → 刻录 → 归还。 */
public enum BurnProcessState implements ProcessState {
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
