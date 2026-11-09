package org.dxy.domain.model.vo;

import lombok.Builder;

/**
 * 值对象：刻录策略配置。
 */
@Builder
public record BurnPolicy(
        BurnMode mode,
        String cron
) {

    public BurnPolicy {
        if (mode == null) {
            throw new IllegalArgumentException("刻录模式不能为空");
        }

        if (mode == BurnMode.SCHEDULED
                && (cron == null || cron.isBlank())) {
            throw new IllegalArgumentException("定时刻录必须配置 cron");
        }

        // 非定时模式不保留无意义的 cron
        if (mode != BurnMode.SCHEDULED) {
            cron = null;
        }
    }

    public boolean isScheduled() {
        return mode == BurnMode.SCHEDULED;
    }
}
