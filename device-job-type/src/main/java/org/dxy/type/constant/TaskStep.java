package org.dxy.type.constant;

/**
 * 任务业务里程碑（事件风暴 Saga 层粒度）。
 */
public enum TaskStep {
    PREPARE,
    LOAD,
    EXECUTE,
    RETURN,
    CLOSED
}
