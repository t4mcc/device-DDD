package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Burn;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.port.repository.BurnRepository;
import org.dxy.infrastructure.converter.BurnConverter;
import org.dxy.type.po.BurnPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
@RequiredArgsConstructor
public class BurnRepositoryImpl implements BurnRepository {

    private final org.dxy.infrastructure.dao.mapper.BurnMapper burnMapper;
    private final BurnConverter converter;

    @Override
    public Burn getById(BurnId burnId) {
        BurnPO po = burnMapper.selectById(burnId.value());
        if (po == null) return null;
        return converter.toDomain(po);
    }

    @Override
    public void save(Burn burn) {
        BurnPO po = converter.toPO(burn);
        po.setCreateTime(LocalDateTime.now());
        po.setUpdateTime(LocalDateTime.now());
        burnMapper.insert(po);
    }

    @Override
    public void update(Burn burn) {
        BurnPO po = converter.toPO(burn);
        po.setUpdateTime(LocalDateTime.now());
        burnMapper.updateById(po);
    }
}
