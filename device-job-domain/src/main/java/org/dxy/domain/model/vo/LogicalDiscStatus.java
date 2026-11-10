package org.dxy.domain.model.vo;

/**
 * 逻辑盘生命周期状态。
 * <p>只有三个核心状态：接收中、已封盘、已完成。刻录任务进度由 BURN 任务表达，逻辑盘不感知。</p>
 */
public enum LogicalDiscStatus {
    /** 接收中：可写，未封盘 */
    OPEN,
    /** 已封盘：数据冻结，等待刻录；刻录期间保持该状态 */
    SEALED,
    /** 已完成：刻录成功，生命周期结束，允许清理 */
    COMPLETED
}
