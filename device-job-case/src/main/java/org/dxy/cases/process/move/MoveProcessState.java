package org.dxy.cases.process.move;

import org.dxy.cases.process.ProcessState;

/**
 * MOVE（装盘）流程状态。
 * <p>FAILED / MANUAL_REQUIRED 是异常终态，正常流程不会进入；
 * 由 ProcessInstance.status 表达生命周期，这里保留以完整描述业务状态。</p>
 */
public enum MoveProcessState implements ProcessState {

    CREATED,
    LOCKED,
    BOUND,
    ROTATED,
    SOURCE_OPENED,
    PICKED,
    SOURCE_CLOSED,
    CARRIED,
    TRAY_EJECTED,
    PLACED,
    TRAY_RETRACTED,
    COMPLETED,
    FAILED,
    MANUAL_REQUIRED;

    @Override
    public String code() {
        return name();
    }
}
