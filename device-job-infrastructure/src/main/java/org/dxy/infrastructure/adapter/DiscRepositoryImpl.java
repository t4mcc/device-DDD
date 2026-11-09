package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DiscAvailability;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.infrastructure.converter.DiscConverter;
import org.dxy.infrastructure.dao.mapper.DiscMapper;
import org.dxy.type.po.DiscPO;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 仓储实现：光盘聚合
 */
@Repository
@RequiredArgsConstructor
public class DiscRepositoryImpl implements DiscRepository {

    private static final String IN_LIBRARY = "IN_LIBRARY";

    private final DiscMapper discMapper;
    private final DiscConverter discConverter;
    private final MagazineRepository magazineRepository;

    @Override
    public Disc getById(DiscId discId) {
        DiscPO po = discMapper.selectById(discId.value());
        return po == null ? null : discConverter.toDomain(po);
    }

    @Override
    public void save(Disc disc) {
        DiscPO po = discConverter.toPO(disc);
        if (discMapper.selectById(po.getId()) == null) {
            discMapper.insert(po);
        } else {
            discMapper.updateById(po);
        }
    }

    @Override
    public List<Disc> findAvailable() {
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getStatus, IN_LIBRARY)
                .eq(DiscPO::getAvailability, DiscAvailability.AVAILABLE.name())
                .isNotNull(DiscPO::getModel);
        return discMapper.selectList(wrapper).stream().map(discConverter::toDomain).toList();
    }

    @Override
    public Disc findByPosition(DeviceId deviceId, int column, int layer, int magazineSlot, int discSlot) {
        Magazine magazine = magazineRepository.findByCoordinate(deviceId, column, layer, magazineSlot);
        if (magazine == null) {
            return null;
        }
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getCurrentType, "IN_MAGAZINE_SLOT")
                .eq(DiscPO::getCurrentMagazineId, magazine.getMagazineId().value())
                .eq(DiscPO::getCurrentSlotIndex, discSlot)
                .last("LIMIT 1");
        DiscPO po = discMapper.selectOne(wrapper);
        return po == null ? null : discConverter.toDomain(po);
    }
}
