package org.dxy.cases.listener;

public interface EventListener<T> {

    void on(T event);
}
