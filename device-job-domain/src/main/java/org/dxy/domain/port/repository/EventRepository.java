package org.dxy.domain.port.repository;

import org.dxy.domain.event.DomainEvent;

import java.util.List;

public interface EventRepository {
    void save(List<DomainEvent> events);
}
