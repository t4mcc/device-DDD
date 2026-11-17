package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.infrastructure.converter.MagazineConverter;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.type.po.MagazinePO;
import org.springframework.stereotype.Repository;


/**
 * 仓储实现：盘匣聚合
 */
@Repository
@RequiredArgsConstructor
public class MagazineRepositoryImpl
        extends AbstractRepository<Magazine, MagazineId, MagazinePO, MagazineService>
        implements MagazineRepository {

    private final MagazineService magazineService;
    private final MagazineConverter magazineConverter;

    @Override
    protected MagazineService service() { return magazineService; }

    @Override
    protected MagazinePO toPO(Magazine magazine) { return magazineConverter.toPO(magazine); }

    @Override
    protected Magazine toDomain(MagazinePO po) { return magazineConverter.toDomain(po); }

    @Override
    protected Long toDatabaseId(MagazineId magazineId) { return magazineId.value(); }

    @Override
    public Magazine getOneByCoordinate(DeviceId deviceId, int column, int layer, int magazineSlot) {
        if (deviceId == null) {
            return null;
        }
        LambdaQueryWrapper<MagazinePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MagazinePO::getDeviceId, deviceId.value())
                .eq(MagazinePO::getColumnNo, column)
                .eq(MagazinePO::getLayerNo, layer)
                .eq(MagazinePO::getMagazineNo, magazineSlot);
        MagazinePO po = magazineService.getOne(wrapper);
        return po == null ? null : magazineConverter.toDomain(po);
    }

}
