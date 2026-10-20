package org.dxy.type.constant;

/**
 * 任务业务里程碑（事件风暴 Saga 层粒度）。
 */
public enum TaskStep {
    /** 准备 */
    PREPARE,
    /** 装载 */
    LOAD,
    /** 执行 */
    EXECUTE,
    /** 归还 */
    RETURN,
    /** 闭环 */
    CLOSED
}
