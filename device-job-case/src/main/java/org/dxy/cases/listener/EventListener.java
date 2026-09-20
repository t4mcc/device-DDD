package org.dxy.cases.listener;

public interface EventListener<T> {

    /**
     * 处理事件
     * @param event 事件对象
     */
    void on(T event);
}