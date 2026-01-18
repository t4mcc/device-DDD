package org.dxy.domain.constant;

public enum ProcessStep {

    /** 初始化 */
    INIT,

    /** 取盘（从盘匣取出） */
    PICK_FROM_MAGAZINE,

    /** 放入光驱 */
    LOAD_TO_DRIVE,

    /** 开始刻录 */
    BURNING,

    /** 翻面 */
    FLIPPING,

    /** 第二面刻录 */
    SECOND_BURNING,

    /** 从光驱取出 */
    UNLOAD_FROM_DRIVE,

    /** 放回盘匣 / 弹出 */
    PLACE_BACK,

    /** 完成 */
    COMPLETED,

    /** 失败 */
    FAILED
}
