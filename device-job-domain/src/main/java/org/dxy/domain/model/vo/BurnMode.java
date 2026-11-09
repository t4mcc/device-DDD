package org.dxy.domain.model.vo;

/**
 * 刻录模式。
 */
public enum BurnMode {
    /** 人工触发刻录 */
    MANUAL,
    /** 逻辑盘满后自动刻录 */
    ON_FULL,
    /** 按 cron 定时刻录 */
    SCHEDULED
}
