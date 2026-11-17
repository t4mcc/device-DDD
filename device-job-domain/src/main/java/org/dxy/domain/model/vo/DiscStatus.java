package org.dxy.domain.model.vo;

/** 光盘介质生命周期状态。 */
public enum DiscStatus {
    /** 空白盘，可以执行刻录。 */
    BLANK,
    /** 已完成刻录并封口，不允许再次写入。 */
    FINALIZED,
    /** 介质损坏，不允许继续使用。 */
    DAMAGED
}
