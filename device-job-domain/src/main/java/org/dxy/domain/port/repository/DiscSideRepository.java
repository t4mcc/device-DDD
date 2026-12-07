package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DiscSideId;

import java.util.Collection;
import java.util.List;

/**
 * 盘面聚合仓储端口。
 */
public interface DiscSideRepository extends BaseRepository<DiscSide, DiscSideId> {

    /** 查询指定光盘的全部盘面，按 A、B 顺序。 */
    List<DiscSide> listByDiscId(DiscId discId);

    /** 按光盘和面类型查询盘面；不存在返回 null。 */
    DiscSide findByDiscIdAndSide(DiscId discId, SideType side);

    /** 批量查询指定光盘的盘面。 */
    List<DiscSide> listByDiscIds(Collection<DiscId> discIds);
}
