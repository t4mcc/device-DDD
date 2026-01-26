package org.dxy.trigger.listener;

public interface EventListener<T> {

    /**
     * 处理事件
     * @param event 事件对象
     */
    void onEvent(T event);
}