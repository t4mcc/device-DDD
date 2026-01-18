package org.dxy.domain.constant;

public enum BurnStrategy {
    /** 普通刻录 */
    NORMAL,

    /** 最小容量优先 */
    MIN_CAPACITY_FIRST,

    /** RAID 优先 */
    RAID_FIRST,

    /** 双写校验 */
    DOUBLE_WRITE_VERIFY,

    /** 仅镜像，不校验 */
    MIRROR_ONLY
}
