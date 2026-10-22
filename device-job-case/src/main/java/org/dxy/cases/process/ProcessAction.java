package org.dxy.cases.process;

/**
 * 流程动作标记：由各流程定义的枚举实现。
 */
public interface ProcessAction {

    /** 持久化/补偿注册表使用的动作码。 */
    String code();
}
