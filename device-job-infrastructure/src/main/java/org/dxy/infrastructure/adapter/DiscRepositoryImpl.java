package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DiscLocationType;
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

import java.util.List;

/**
 * 仓储实现：光盘聚合
 */
@Repository
@RequiredArgsConstructor
public class DiscRepositoryImpl
        extends AbstractRepository<Disc, DiscId, DiscPO, DiscService>
        implements DiscRepository {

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
    public boolean existsBySerialNumber(DiscSerialNumber serialNumber) {
        if (serialNumber == null) {
            return false;
        }
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getSerialNumber, serialNumber.value());
        return discService.count(wrapper) > 0;
    }

    @Override
    public List<Disc> listAvailable() {
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getCurrentType, DiscLocationType.IN_MAGAZINE_SLOT.name())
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
                .eq(DiscPO::getCurrentType, DiscLocationType.IN_MAGAZINE_SLOT.name())
                .in(DiscPO::getCurrentMagazineId, ids)
                .eq(DiscPO::getModel, model.getModel())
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
        wrapper.eq(DiscPO::getCurrentType, DiscLocationType.IN_MAGAZINE_SLOT.name())
                .eq(DiscPO::getCurrentMagazineId, magazine.getMagazineId().value())
                .eq(DiscPO::getCurrentSlotIndex, discSlot);
        DiscPO po = discService.getOne(wrapper);
        return po == null ? null : discConverter.toDomain(po);
    }

    @Override
    public Disc findByCurrentDrive(org.dxy.domain.model.vo.id.DriveId driveId) {
        if (driveId == null || driveId.value() == null) {
            return null;
        }
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getCurrentType, DiscLocationType.IN_DRIVE.name())
                .eq(DiscPO::getCurrentDriveId, driveId.value())
                .last("limit 1");
        DiscPO po = discService.getOne(wrapper);
        return po == null ? null : discConverter.toDomain(po);
    }

    @Override
    public Disc findCarried(DeviceId deviceId) {
        if (deviceId == null || deviceId.value() == null) {
            return null;
        }
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getCurrentType, DiscLocationType.CARRIED.name())
                .eq(DiscPO::getDeviceId, deviceId.value())
                .last("limit 1");
        DiscPO po = discService.getOne(wrapper);
        return po == null ? null : discConverter.toDomain(po);
    }

    @Override
    public Disc findByCurrentSlot(MagazineId magazineId, int slotIndex) {
        if (magazineId == null || magazineId.value() == null || slotIndex < 1) {
            return null;
        }
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getCurrentType, DiscLocationType.IN_MAGAZINE_SLOT.name())
                .eq(DiscPO::getCurrentMagazineId, magazineId.value())
                .eq(DiscPO::getCurrentSlotIndex, slotIndex)
                .last("limit 1");
        DiscPO po = discService.getOne(wrapper);
        return po == null ? null : discConverter.toDomain(po);
    }

}
