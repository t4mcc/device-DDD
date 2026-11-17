package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DiscAvailability;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscSerialNumber;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.infrastructure.converter.DiscConverter;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.type.po.DiscPO;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * 仓储实现：光盘聚合
 */
@Repository
@RequiredArgsConstructor
public class DiscRepositoryImpl
        extends AbstractRepository<Disc, DiscId, DiscPO, DiscService>
        implements DiscRepository {

    private static final String IN_LIBRARY = "IN_LIBRARY";

    private final DiscService discService;
    private final DiscConverter discConverter;
    private final MagazineRepository magazineRepository;

    @Override
    protected DiscService service() { return discService; }

    @Override
    protected DiscPO toPO(Disc disc) { return discConverter.toPO(disc); }

    @Override
    protected Disc toDomain(DiscPO po) { return discConverter.toDomain(po); }

    @Override
    protected Long toDatabaseId(DiscId discId) { return discId.value(); }

    @Override
    public Disc getById(DiscId discId) {
        DiscPO po = discService.getById(discId.value());
        return po == null ? null : discConverter.toDomain(po);
    }

    @Override
    public boolean existsBySerialNumber(DiscSerialNumber serialNumber) {
        if (serialNumber == null) {
            return false;
        }
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getSerialNumber, serialNumber.value());
        return discService.count(wrapper) > 0;
    }

    @Override
    public List<Disc> listByIds(Collection<DiscId> discIds) {
        if (discIds.isEmpty()) {
            return List.of();
        }
        return discService.listByIds(discIds.stream().map(DiscId::value).toList()).stream()
                .map(discConverter::toDomain)
                .toList();
    }

    @Override
    public boolean existsById(DiscId discId) {
        return discId != null && discService.getById(discId.value()) != null;
    }

    @Override
    public List<Disc> listAvailable() {
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getStatus, IN_LIBRARY)
                .eq(DiscPO::getAvailability, DiscAvailability.AVAILABLE.name())
                .isNotNull(DiscPO::getModel);
        return discService.list(wrapper).stream().map(discConverter::toDomain).toList();
    }

    @Override
    public List<Disc> listAvailableForStrategy(DeviceId deviceId, List<MagazineId> magazineIds, DiscModel model) {
        if (deviceId == null || magazineIds == null || magazineIds.isEmpty() || model == null) {
            return List.of();
        }
        List<Long> ids = magazineIds.stream().map(MagazineId::value).toList();
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getDeviceId, deviceId.value())
                .in(DiscPO::getHomeMagazineId, ids)
                .eq(DiscPO::getCurrentType, "IN_MAGAZINE_SLOT")
                .in(DiscPO::getCurrentMagazineId, ids)
                .eq(DiscPO::getModel, model.getModel())
                .eq(DiscPO::getStatus, IN_LIBRARY)
                .eq(DiscPO::getAvailability, DiscAvailability.AVAILABLE.name())
                .orderByAsc(DiscPO::getId);
        return discService.list(wrapper).stream().map(discConverter::toDomain).toList();
    }

    @Override
    public Disc getOneByPosition(DeviceId deviceId, int column, int layer, int magazineSlot, int discSlot) {
        Magazine magazine = magazineRepository.getOneByCoordinate(deviceId, column, layer, magazineSlot);
        if (magazine == null) {
            return null;
        }
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getCurrentType, "IN_MAGAZINE_SLOT")
                .eq(DiscPO::getCurrentMagazineId, magazine.getMagazineId().value())
                .eq(DiscPO::getCurrentSlotIndex, discSlot);
        DiscPO po = discService.getOne(wrapper);
        return po == null ? null : discConverter.toDomain(po);
    }

    @Override
    public List<Disc> list() {
        return discService.list().stream().map(discConverter::toDomain).toList();
    }

    @Override
    public long count() {
        return discService.count();
    }

}
