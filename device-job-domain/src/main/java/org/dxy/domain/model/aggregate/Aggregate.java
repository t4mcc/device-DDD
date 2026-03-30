package org.dxy.domain.model.aggregate;

import org.dxy.domain.event.DomainEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * @ description: 抽象类，不能直接 new AggregateRoot()
 * 目的是让所有聚合（RobotAggregate、DiscAggregate 等）继承它
 * 所有聚合都自动拥有：
 * domainEvents 列表
 * getDomainEvents()
 * clearDomainEvents()
 * addDomainEvent()
 * @ author: dxy
 * @ createTime: 2026/3/24 22:44
 */
public abstract class Aggregate {
    // 所有聚合的默认事件列表
    private final List<DomainEvent> domainEvents = new ArrayList<>();


    /**
     * 获取并清空领域事件
     */
    public List<DomainEvent> pullDomainEvents() {
        List<DomainEvent> events = new ArrayList<>(this.domainEvents);
        this.domainEvents.clear();
        return events;
    }


    /**
     * 获取聚合产生的领域事件（返回副本，保证封装性）
     */
    public List<DomainEvent> getDomainEvents() {
        return new ArrayList<>(domainEvents);
    }

    /**
     * 清理领域事件
     */
    public void clearDomainEvents() {
        domainEvents.clear();
    }

    /**
     * 聚合内部方法调用，用于添加领域事件
     */
    protected void addDomainEvent(DomainEvent event) {
        if (event != null) {
            domainEvents.add(event);
        }
    }
}
