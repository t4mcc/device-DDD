package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.id.MagazineId;

import java.util.List;

public interface MagazineRepository {

    Magazine getById(MagazineId magazineId);

    /** 按物理坐标（列、层、盘匣号）定位盘匣。 */
    Magazine findByCoordinate(int column, int layer, int slot);

    void save(Magazine magazine);

    List<Magazine> findAll();
}
