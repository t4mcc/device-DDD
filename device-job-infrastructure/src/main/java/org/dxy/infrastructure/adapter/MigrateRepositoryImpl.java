package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Migrate;
import org.dxy.domain.model.vo.id.MigrateId;
import org.dxy.domain.port.repository.MigrateRepository;
import org.dxy.infrastructure.converter.MigrateConverter;
import org.dxy.infrastructure.dao.mapper.MigrateMapper;
import org.dxy.type.po.MigratePO;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MigrateRepositoryImpl implements MigrateRepository {

    private final MigrateMapper migrateMapper;
    private final MigrateConverter migrateConverter;

    @Override
    public Migrate getById(MigrateId migrateId) {
        MigratePO po = migrateMapper.selectById(migrateId.value());
        return migrateConverter.toDomain(po);
    }

    @Override
    public void save(Migrate migrate) {
        MigratePO po = migrateConverter.toPO(migrate);
        migrateMapper.insert(po);
    }

    @Override
    public void update(Migrate migrate) {
        MigratePO po = migrateConverter.toPO(migrate);
        migrateMapper.updateById(po);
    }
}
