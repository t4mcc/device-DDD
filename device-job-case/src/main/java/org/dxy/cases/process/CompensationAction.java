package org.dxy.cases.process;

/**
 * 单个动作的逆向补偿。实现必须幂等：目标状态已恢复时直接返回。
 */
@FunctionalInterface
public interface CompensationAction {

    void compensate(ProcessContext context, CompensationEntry entry) throws Exception;
}
