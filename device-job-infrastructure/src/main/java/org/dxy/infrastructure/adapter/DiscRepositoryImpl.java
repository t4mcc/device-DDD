package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.infrastructure.converter.DiscConverter;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.type.po.DiscPO;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Repository
@RequiredArgsConstructor
public class DiscRepositoryImpl implements DiscRepository {

    private final DiscService discService;
    private final DiscConverter discConverter;

    @Override
    public Disc getById(DiscId discId) {
        DiscPO po = discService.getById(discId.value());
        if (po == null) return null;
        return discConverter.toDomain(po);
    }

    @Override
    public void save(Disc disc) {
        DiscPO po = discConverter.toPO(disc);
        discService.updateById(po);
    }

    @Override
    public List<Disc> findAvailable() {
        return discService.list().stream()
                .filter(po -> "AVAILABLE".equals(po.getStatus()))
                .map(discConverter::toDomain)
                .collect(Collectors.toList());
    }
}
