package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Migrate;
import org.dxy.domain.model.vo.id.MigrateId;

public interface MigrateRepository {

    Migrate getById(MigrateId migrateId);

    void save(Migrate migrate);

    void update(Migrate migrate);
}
