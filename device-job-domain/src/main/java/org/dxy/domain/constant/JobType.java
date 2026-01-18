package org.dxy.domain.constant;

public enum JobType {
    /** 放盘（从盘匣 -> 光驱） */
    LOAD,

    /** 刻录 */
    BURN,

    /** 翻盘 */
    FLIP,

    /** 出盘（从光驱 -> 弹出仓 / 盘匣） */
    UNLOAD,

    /** 全流程（放盘 + 刻录 + 翻盘 + 再刻录 + 出盘） */
    FULL_PROCESS
}
