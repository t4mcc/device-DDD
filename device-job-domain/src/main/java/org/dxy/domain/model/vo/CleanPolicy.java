package org.dxy.domain.model.vo;

import lombok.Builder;

/**
 * 值对象：清理策略配置。
 */
@Builder
public record CleanPolicy(
        CleanMode mode,
        String cron
) {

    public CleanPolicy {
        if (mode == null) {
            throw new IllegalArgumentException("清理模式不能为空");
        }

        if (mode == CleanMode.SCHEDULED
                && (cron == null || cron.isBlank())) {
            throw new IllegalArgumentException("定时清理必须配置 cron");
        }

        // 非定时模式不保留无意义的 cron
        if (mode != CleanMode.SCHEDULED) {
            cron = null;
        }
    }

    public boolean isScheduled() {
        return mode == CleanMode.SCHEDULED;
    }
}
