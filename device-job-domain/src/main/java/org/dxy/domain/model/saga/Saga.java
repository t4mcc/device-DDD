package org.dxy.domain.model.saga;

import org.dxy.domain.event.DomainEvent;

public interface Saga<T> {
    void start(T context);
    void handleEvent(DomainEvent event, T context);
    void compensate(T context);
}