package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.infrastructure.converter.DeviceConverter;
import org.dxy.type.po.DevicePO;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DeviceRepositoryImpl implements DeviceRepository {

    private final org.dxy.infrastructure.dao.mapper.DeviceMapper deviceMapper;
    private final DeviceConverter deviceConverter;

    @Override
    public Device load(DeviceId deviceId) {
        DevicePO po = deviceMapper.selectById(deviceId.value());
        if (po == null) {
            return null;
        }
        return deviceConverter.toDomain(po);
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
