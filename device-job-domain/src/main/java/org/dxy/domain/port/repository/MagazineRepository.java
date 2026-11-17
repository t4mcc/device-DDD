package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;

import java.util.List;

public interface MagazineRepository extends BaseRepository<Magazine, MagazineId> {

    /** 在指定设备内按物理坐标（列、层、盘匣号）定位盘匣。 */
    Magazine getOneByCoordinate(DeviceId deviceId, int column, int layer, int magazineSlot);

    List<Magazine> list();
}
