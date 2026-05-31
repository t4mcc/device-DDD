package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.infrastructure.converter.DeviceMapper;
import org.dxy.infrastructure.dao.mapper.DiscMapper;
import org.dxy.infrastructure.dao.mapper.DriveMapper;
import org.dxy.infrastructure.dao.mapper.MagazineMapper;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.dxy.type.po.DiscPO;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class DeviceRepositoryImpl implements DeviceRepository {

    private final org.dxy.infrastructure.dao.mapper.DeviceMapper deviceMapper;
    private final DriveMapper driveMapper;
    private final MagazineMapper magazineMapper;
    private final DiscMapper discMapper;
    private final DeviceMapper deviceConverter;

    @Override
    public Device load(DeviceId deviceId) {
        DevicePO po = deviceMapper.selectById(deviceId.value());
        if (po == null) {
            return null;
        }
        Device device = deviceConverter.toDomain(po);

        List<DrivePO> drives = driveMapper.selectList(
                new LambdaQueryWrapper<DrivePO>().eq(DrivePO::getDeviceId, po.getId()));
        List<MagazinePO> magazines = magazineMapper.selectList(
                new LambdaQueryWrapper<MagazinePO>().eq(MagazinePO::getDeviceId, po.getId()));
        List<DiscPO> discs = discMapper.selectList(
                new LambdaQueryWrapper<DiscPO>().eq(DiscPO::getDeviceId, po.getId()));

        device.syncResources(
                List.of(),
                drives.stream().map(d -> DriveId.of(d.getId())).toList(),
                magazines.stream().map(m -> MagazineId.of(m.getId())).toList(),
                discs.stream().map(d -> DiscId.of(d.getId())).toList());
        return device;
    }

    @Override
    public void save(Device device) {
        DevicePO po = deviceConverter.toPO(device);
        DevicePO existing = deviceMapper.selectById(po.getId());
        if (existing == null) {
            deviceMapper.insert(po);
        } else {
            deviceMapper.updateById(po);
        }
    }
}
