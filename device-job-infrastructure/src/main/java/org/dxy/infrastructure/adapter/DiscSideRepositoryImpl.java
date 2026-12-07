package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DiscSideId;
import org.dxy.domain.port.repository.DiscSideRepository;
import org.dxy.infrastructure.converter.DiscSideConverter;
import org.dxy.infrastructure.dao.service.DiscSideService;
import org.dxy.type.po.DiscSidePO;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * 仓储实现：光盘盘面。
 */
@Repository
@RequiredArgsConstructor
public class DiscSideRepositoryImpl
        extends AbstractRepository<DiscSide, DiscSideId, DiscSidePO, DiscSideService>
        implements DiscSideRepository {

    private final DiscSideService discSideService;
    private final DiscSideConverter discSideConverter;

    @Override
    protected DiscSideService service() {
        return discSideService;
    }

    @Override
    protected DiscSidePO toPO(DiscSide side) {
        return discSideConverter.toPO(side);
    }

    @Override
    protected DiscSide toDomain(DiscSidePO po) {
        return discSideConverter.toDomain(po);
    }

    @Override
    protected Long toDatabaseId(DiscSideId discSideId) {
        return discSideId.value();
    }

    @Override
    public List<DiscSide> listByDiscId(DiscId discId) {
        if (discId == null || discId.value() == null) {
            return List.of();
        }
        LambdaQueryWrapper<DiscSidePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscSidePO::getDiscId, discId.value())
                .orderByAsc(DiscSidePO::getSide);
        return discSideService.list(wrapper).stream().map(discSideConverter::toDomain).toList();
    }

    @Override
    public DiscSide findByDiscIdAndSide(DiscId discId, SideType side) {
        if (discId == null || discId.value() == null || side == null) {
            return null;
        }
        LambdaQueryWrapper<DiscSidePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscSidePO::getDiscId, discId.value())
                .eq(DiscSidePO::getSide, side.name())
                .last("limit 1");
        DiscSidePO po = discSideService.getOne(wrapper);
        return po == null ? null : discSideConverter.toDomain(po);
    }

    @Override
    public List<DiscSide> listByDiscIds(Collection<DiscId> discIds) {
        if (discIds == null || discIds.isEmpty()) {
            return List.of();
        }
        List<Long> ids = discIds.stream()
                .filter(id -> id != null && id.value() != null)
                .map(DiscId::value)
                .toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<DiscSidePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(DiscSidePO::getDiscId, ids)
                .orderByAsc(DiscSidePO::getDiscId)
                .orderByAsc(DiscSidePO::getSide);
        return discSideService.list(wrapper).stream().map(discSideConverter::toDomain).toList();
    }
}
