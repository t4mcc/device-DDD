package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.infrastructure.converter.DiscMapper;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.type.po.DiscPO;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class DiscRepositoryImpl implements DiscRepository {

    private final DiscService discService;
    private final DiscMapper discMapper;

    @Override
    public Disc getById(DiscId discId) {
        DiscPO po = discService.getById(discId.value());
        if (po == null) return null;
        return discMapper.toDomain(po);
    }

    @Override
    public void save(Disc disc) {
        DiscPO po = discMapper.toPO(disc);
        discService.updateById(po);
    }
}
