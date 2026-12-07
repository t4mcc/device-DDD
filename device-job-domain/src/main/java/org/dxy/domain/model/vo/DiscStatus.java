package org.dxy.domain.model.vo;

/**
 * 光盘介质生命周期状态（兼容旧数据使用）。
 *
 * @deprecated 介质生命周期已迁移到 {@link DiscSideStatus}，新代码应按盘面处理。
 */
@Deprecated
public enum DiscStatus {
    /** 介质生命周期尚未确认 */
    UNKNOWN,
    /** 空白盘，可以执行刻录 */
    BLANK,
    /** 已刻录但未封口，介质层面仍允许继续写入 */
    UNFINALIZED,
    /** 已完成刻录并封口，不允许再次写入 */
    FINALIZED,
    /** 介质损坏，不允许继续使用 */
    DAMAGED;

    /**
     * 映射到盘面状态；UNKNOWN 没有对应盘面状态。
     *
     * @return 盘面状态，UNKNOWN 返回 null
     */
    public DiscSideStatus toSideStatus() {
        return switch (this) {
            case BLANK -> DiscSideStatus.UNUSED;
            case UNFINALIZED -> DiscSideStatus.WRITING;
            case FINALIZED -> DiscSideStatus.CLOSED;
            case DAMAGED -> DiscSideStatus.ABNORMAL;
            case UNKNOWN -> null;
        };
    }
}
