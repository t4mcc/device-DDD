package org.dxy.type.constant;

public enum JobType {

    /** 烧录：盘匣 → 光驱 */
    BURN_MOVE,

    /** 烧录：光驱 → 盘匣 */
    BURN_RETURN,

    /** 回迁：盘匣 → 光驱 */
    MIGRATE_MOVE,

    /** 回迁：光驱 → 盘匣 */
    MIGRATE_RETURN,

    /** 扫描：盘匣 → 光驱 */
    SCAN_MOVE,

    /** 扫描：光驱 → 盘匣 */
    SCAN_RETURN
}
