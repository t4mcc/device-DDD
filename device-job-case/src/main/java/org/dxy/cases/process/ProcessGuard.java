package org.dxy.cases.process;

/**
 * 阶段执行守卫：每步动作后确认任务仍可继续。
 */
@FunctionalInterface
public interface ProcessGuard {
    void check();
}
