package org.dxy.domain.model.vo;

/**
 * 清理模式。
 */
public enum CleanMode {
    /** 人工触发清理 */
    MANUAL,
    /** 刻录完成后清理 */
    AFTER_BURN,
    /** 按 cron 定时清理 */
    SCHEDULED
}
