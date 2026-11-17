package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.exception.DiscSerialNumberConflictException;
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
import org.dxy.infrastructure.dao.mapper.DiscMapper;
import org.dxy.type.po.DiscPO;
import org.springframework.dao.DuplicateKeyException;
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
    public boolean existsBySerialNumber(DiscSerialNumber serialNumber) {
        if (serialNumber == null) {
            return false;
        }
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getSerialNumber, serialNumber.value());
        return discMapper.selectCount(wrapper) > 0;
    }

    @Override
    public void save(Disc disc) {
        DiscPO po = discConverter.toPO(disc);
        DiscPO existing = discMapper.selectById(po.getId());
        if (existing == null) {
            insert(po);
            return;
        }
        // 一张光盘一旦绑定底层序列号，不允许清空或改绑
        if (existing.getSerialNumber() != null
                && !existing.getSerialNumber().equals(po.getSerialNumber())) {
            throw new DiscSerialNumberConflictException("光盘序列号已绑定，不能修改: " + po.getId());
        }
        update(po);
    }

    private void insert(DiscPO po) {
        try {
            discMapper.insert(po);
        } catch (DuplicateKeyException ex) {
            throw new DiscSerialNumberConflictException(
                    "光盘序列号已被其他光盘绑定: " + po.getSerialNumber(), ex);
        }
    }

    private void update(DiscPO po) {
        try {
            discMapper.updateById(po);
        } catch (DuplicateKeyException ex) {
            throw new DiscSerialNumberConflictException(
                    "光盘序列号已被其他光盘绑定: " + po.getSerialNumber(), ex);
        }
    }

    @Override
    public List<Disc> listAvailable() {
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getStatus, IN_LIBRARY)
                .eq(DiscPO::getAvailability, DiscAvailability.AVAILABLE.name())
                .isNotNull(DiscPO::getModel);
        return discMapper.selectList(wrapper).stream().map(discConverter::toDomain).toList();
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
        return discMapper.selectList(wrapper).stream().map(discConverter::toDomain).toList();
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
                .eq(DiscPO::getCurrentSlotIndex, discSlot)
                .last("LIMIT 1");
        DiscPO po = discMapper.selectOne(wrapper);
        return po == null ? null : discConverter.toDomain(po);
    }
}
