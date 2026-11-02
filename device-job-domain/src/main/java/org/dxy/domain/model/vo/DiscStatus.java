package org.dxy.domain.model.vo;

/**
 * 光盘物理状态（事件风暴 Disc.status）。
 */
public enum DiscStatus {
    /** 在库（位于盘匣槽位） */
    IN_LIBRARY,
    /** 机械手携带中 */
    CARRIED,
    /** 在光驱内 */
    IN_DRIVE,
    /** 异常暂态（掉盘/卡盘，待人工恢复） */
    ABNORMAL,
    /** 出库离线 */
    OUT_LIBRARY,
    /** 故障损坏 */
    BROKEN
}
