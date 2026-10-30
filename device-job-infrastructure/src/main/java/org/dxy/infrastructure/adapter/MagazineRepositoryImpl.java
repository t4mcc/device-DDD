package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.infrastructure.converter.MagazineConverter;
import org.dxy.infrastructure.dao.mapper.MagazineMapper;
import org.dxy.type.po.MagazinePO;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 仓储实现：盘匣聚合
 */
@Repository
@RequiredArgsConstructor
public class MagazineRepositoryImpl implements MagazineRepository {

    private final MagazineMapper magazineMapper;
    private final MagazineConverter magazineConverter;

    @Override
    public Magazine getById(MagazineId magazineId) {
        MagazinePO po = magazineMapper.selectById(magazineId.value());
        if (po == null) {
            Magazine created = Magazine.create(null, magazineId, null, null, magazineId.value().intValue());
            magazineMapper.insert(magazineConverter.toPO(created));
            return created;
        }
        return magazineConverter.toDomain(po);
    }

    @Override
    public Magazine findByCoordinate(DeviceId deviceId, int column, int layer, int magazineSlot) {
        if (deviceId == null) {
            return null;
        }
        QueryWrapper<MagazinePO> wrapper = new QueryWrapper<>();
        wrapper.eq("device_id", deviceId.value())
                .eq("column_no", column)
                .eq("layer_no", layer)
                .eq("magazine_no", magazineSlot);
        MagazinePO po = magazineMapper.selectOne(wrapper);
        return po == null ? null : magazineConverter.toDomain(po);
    }

    @Override
    public void save(Magazine magazine) {
        MagazinePO po = magazineConverter.toPO(magazine);
        if (magazineMapper.selectById(po.getId()) == null) {
            magazineMapper.insert(po);
        } else {
            magazineMapper.updateById(po);
        }
    }

    @Override
    public List<Magazine> findAll() {
        return magazineMapper.selectList(null).stream().map(magazineConverter::toDomain).toList();
    }
}
