package org.dxy.domain.model.vo;

/**
 * 逻辑盘生命周期状态。
 */
public enum LogicalDiscStatus {
    /** 正在接收文件 */
    OPEN,
    /** 已封盘，等待选盘/刻录 */
    FULL,
    /** 已创建刻录任务 */
    BURNING,
    /** 刻录成功 */
    BURNED,
    /** 刻录失败或取消 */
    BURN_FAILED
}
