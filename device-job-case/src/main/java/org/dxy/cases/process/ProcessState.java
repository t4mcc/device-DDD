package org.dxy.cases.process;

/**
 * 流程状态标记：由各流程定义的枚举实现。
 */
public interface ProcessState {

    /** 持久化/转移表使用的状态码。 */
    String code();
}
