package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.DiscAggregate;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.port.DiscRepository;
import org.dxy.domain.port.EventRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/12 22:38
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class DiscRepositoryImpl implements DiscRepository {


    @Override
    public DiscAggregate getById(DiscId discId) {
        return null;
    }
}
