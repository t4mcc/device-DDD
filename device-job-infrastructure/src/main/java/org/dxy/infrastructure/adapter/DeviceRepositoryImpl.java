package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.infrastructure.converter.DeviceConverter;
import org.dxy.infrastructure.dao.mapper.DeviceMapper;
import org.dxy.type.po.DevicePO;
import org.springframework.stereotype.Repository;

/**
 * 仓储实现：设备聚合
 */
@Repository
@RequiredArgsConstructor
public class DeviceRepositoryImpl implements DeviceRepository {

    private final DeviceMapper deviceMapper;
    private final DeviceConverter deviceConverter;

    @Override
    public Device load(DeviceId deviceId) {
        DevicePO po = deviceMapper.selectById(deviceId.value());
        return po == null ? null : deviceConverter.toDomain(po);
    }

    @Override
    public void save(Device device) {
        DevicePO po = deviceConverter.toPO(device);
        if (deviceMapper.selectById(po.getId()) == null) {
            deviceMapper.insert(po);
        } else {
            deviceMapper.updateById(po);
        }
    }
}
