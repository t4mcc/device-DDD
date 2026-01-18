package org.dxy.domain.port;

import org.dxy.domain.constant.Capability;
import org.dxy.domain.constant.ResourceStatus;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.JobContext;

import java.util.Set;
/**
 * @description  可调度资源抽象接口
 * @param
 * @return
 * @date: 2026/1/18 20:28
 * @auther dxy
 */
public interface SchedulableResource {

    /**
     * 获取资源唯一标识
     */
    Long getId();

    /**
     * 获取该资源支持的能力集合
     * 例如：刻录、翻盘、装盘、出盘、移动托盘、机械手操作等。
     */
    Set<Capability> getCapabilities();

    /**
     * 获取资源当前状态
     * 状态通常是一个有限状态机，例如：
     * IDLE、BUSY、OFFLINE、FAULT 等。
     *
     * @return 当前资源状态
     */
    ResourceStatus getStatus();

    /**
     * 设置资源状态（不推荐外部直接调用）
     */
    void setStatus(ResourceStatus status);


    /**
     * 是否可以执行某个能力
     */
    boolean supports(Capability capability);

    /**
     * 是否可被调度（综合状态判断）
     */
    boolean isAvailable();

    /**
     * 尝试占用资源（用于调度）
     */
    boolean tryAcquire(JobContext job);

    /**
     * 释放资源
     */
    void release(JobContext job);

    void onEvent(DomainEvent event);

}
