package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.dao.mapper.DeviceMapper;
import org.dxy.infrastructure.dao.mapper.DriveMapper;
import org.dxy.infrastructure.dao.mapper.MagazineMapper;
import org.dxy.infrastructure.dao.mapper.DiscMapper;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.dxy.type.po.DiscPO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DeviceQueryService {

    private final DeviceMapper deviceMapper;
    private final DriveMapper driveMapper;
    private final MagazineMapper magazineMapper;
    private final DiscMapper discMapper;

    public List<DevicePO> listDevices() {
        return deviceMapper.selectList(null);
    }

    public List<DrivePO> listDrivesByDeviceId(Long deviceId) {
        return driveMapper.selectList(
                new LambdaQueryWrapper<DrivePO>().eq(DrivePO::getDeviceId, deviceId));
    }

    public List<MagazinePO> listMagazinesByDeviceId(Long deviceId) {
        return magazineMapper.selectList(
                new LambdaQueryWrapper<MagazinePO>().eq(MagazinePO::getDeviceId, deviceId));
    }

    public List<DiscPO> listDiscsByDeviceId(Long deviceId) {
        return discMapper.selectList(
                new LambdaQueryWrapper<DiscPO>().eq(DiscPO::getDeviceId, deviceId));
    }
}
