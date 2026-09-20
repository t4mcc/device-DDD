package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.dao.mapper.DevicePositionViewMapper;
import org.dxy.type.po.DevicePositionViewPO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DevicePositionViewService {

    private final DevicePositionViewMapper mapper;

    public void insert(DevicePositionViewPO po) {
        po.setChangedTime(LocalDateTime.now());
        mapper.insert(po);
    }

    public List<DevicePositionViewPO> listByDeviceId(Long deviceId) {
        LambdaQueryWrapper<DevicePositionViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DevicePositionViewPO::getDeviceId, deviceId).orderByDesc(DevicePositionViewPO::getChangedTime);
        return mapper.selectList(wrapper);
    }

    public List<DevicePositionViewPO> listByDriveId(Long driveId) {
        LambdaQueryWrapper<DevicePositionViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DevicePositionViewPO::getDriveId, driveId).orderByDesc(DevicePositionViewPO::getChangedTime);
        return mapper.selectList(wrapper);
    }

    public List<DevicePositionViewPO> listAll() {
        LambdaQueryWrapper<DevicePositionViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(DevicePositionViewPO::getChangedTime);
        return mapper.selectList(wrapper);
    }
}
