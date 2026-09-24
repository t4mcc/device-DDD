package org.dxy.cases.listener;

/**
 * 事件监听接口：Guava EventBus 订阅者标记
 */
public interface EventListener<T> {

    void on(T event);
}
