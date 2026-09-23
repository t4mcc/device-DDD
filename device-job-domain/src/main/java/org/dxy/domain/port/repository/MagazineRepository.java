package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.id.MagazineId;

import java.util.List;

public interface MagazineRepository {

    Magazine getById(MagazineId magazineId);

    void save(Magazine magazine);

    List<Magazine> findAll();
}
