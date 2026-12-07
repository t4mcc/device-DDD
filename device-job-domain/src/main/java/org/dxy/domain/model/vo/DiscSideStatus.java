package org.dxy.domain.model.vo;

/**
 * 光盘盘面状态：逐面独立维护，不因另一面封盘而改变。
 */
public enum DiscSideStatus {

    /** 未使用 */
    UNUSED,

    /** 写入中 */
    WRITING,

    /** 已写满：容量用尽，不能再写入 */
    FULL,

    /** 已封盘：只读，不能再写入 */
    CLOSED,

    /** 异常：不能写入，需人工处理 */
    ABNORMAL;

    /**
     * 是否允许迁移到目标状态。
     *
     * @param next 目标状态
     * @return true 表示允许
     */
    public boolean canTransitionTo(DiscSideStatus next) {
        if (next == null) {
            return false;
        }
        return switch (this) {
            case UNUSED -> next == WRITING || next == FULL || next == CLOSED || next == ABNORMAL;
            case WRITING -> next == FULL || next == CLOSED || next == ABNORMAL;
            case FULL -> next == CLOSED || next == ABNORMAL;
            case CLOSED -> next == ABNORMAL;
            case ABNORMAL -> next == UNUSED;
        };
    }

    /** 是否还能写入文件块。 */
    public boolean isWritable() {
        return this == UNUSED || this == WRITING;
    }

    public boolean isClosed() {
        return this == CLOSED;
    }

    public boolean isAbnormal() {
        return this == ABNORMAL;
    }
}
