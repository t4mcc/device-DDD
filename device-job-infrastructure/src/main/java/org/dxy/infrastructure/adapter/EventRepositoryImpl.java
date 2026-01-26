package org.dxy.infrastructure.adapter;

import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.port.EventRepository;

import java.util.List;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/26 21:54
 */
public class EventRepositoryImpl implements EventRepository {

    @Override
    public void save(List<DomainEvent> events) {

    }
}
