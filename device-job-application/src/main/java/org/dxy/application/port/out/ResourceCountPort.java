package org.dxy.application.port.out;

/**
 * 资源数量端口（读模型/监控）。
 *
 * <p>由资源事件驱动，维护可用光盘、空闲光驱的实时计数。
 * 数量以状态变化的行数为准，事件只做增量更新。</p>
 */
public interface ResourceCountPort {

    void incrementAvailableDisc();

    void decrementAvailableDisc();

    void incrementIdleDrive();

    void decrementIdleDrive();
}
