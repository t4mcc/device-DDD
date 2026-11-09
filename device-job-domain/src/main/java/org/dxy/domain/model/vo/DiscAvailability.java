package org.dxy.domain.model.vo;

/**
 * 光盘业务可用性，与物理状态 {@link DiscStatus} 分离。
 */
public enum DiscAvailability {
    /** 待确认规格（型号/容量未登记） */
    PENDING,
    /** 可用 */
    AVAILABLE,
    /** 人工禁用 */
    DISABLED
}
