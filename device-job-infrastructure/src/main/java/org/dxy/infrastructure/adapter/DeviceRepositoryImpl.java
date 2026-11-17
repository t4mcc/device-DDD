package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.DeviceComposition;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.infrastructure.converter.DeviceConverter;
import org.dxy.infrastructure.converter.DiscConverter;
import org.dxy.infrastructure.converter.DriveConverter;
import org.dxy.infrastructure.converter.MagazineConverter;
import org.dxy.infrastructure.dao.mapper.DeviceMapper;
import org.dxy.infrastructure.dao.service.AlarmRecordService;
import org.dxy.infrastructure.dao.service.DeviceService;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.type.po.AlarmPO;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * 仓储实现：设备聚合
 */
@Repository
@RequiredArgsConstructor
@Slf4j
public class DeviceRepositoryImpl implements DeviceRepository {

    private final DeviceMapper deviceMapper;
    private final DeviceService deviceService;
    private final DriveService driveService;
    private final MagazineService magazineService;
    private final DiscService discService;
    private final AlarmRecordService alarmService;
    private final DeviceConverter deviceConverter;
    private final DriveConverter driveConverter;
    private final MagazineConverter magazineConverter;
    private final DiscConverter discConverter;

    @Override
    public Device getById(DeviceId deviceId) {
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

    @Override
    @Transactional
    public void save(DeviceComposition composition, String deviceName) {
        DevicePO devicePO = deviceConverter.toPO(composition.device());
        devicePO.setDeviceName(deviceName);
        deviceService.saveOrUpdate(devicePO);

        if (!composition.drives().isEmpty()) {
            driveService.saveBatch(composition.drives().stream().map(driveConverter::toPO).toList());
        }
        if (!composition.magazines().isEmpty()) {
            magazineService.saveBatch(composition.magazines().stream().map(magazineConverter::toPO).toList());
        }
        if (!composition.discs().isEmpty()) {
            discService.saveBatch(composition.discs().stream().map(discConverter::toPO).toList());
        }
        log.info("[设备建档存储] 完成 | deviceId={}, drives={}, magazines={}, discs={}",
                composition.device().getDeviceId().value(), composition.drives().size(),
                composition.magazines().size(), composition.discs().size());
    }

    @Override
    public boolean hasResources(DeviceId deviceId) {
        if (deviceId == null) {
            return false;
        }
        return magazineService.count(
                new LambdaQueryWrapper<MagazinePO>().eq(MagazinePO::getDeviceId, deviceId.value())) > 0;
    }

    @Override
    @Transactional
    public void removeById(DeviceId deviceId) {
        if (deviceId == null) {
            return;
        }
        Long id = deviceId.value();
        alarmService.remove(new LambdaQueryWrapper<AlarmPO>().eq(AlarmPO::getDeviceId, id));
        discService.remove(new LambdaQueryWrapper<DiscPO>().eq(DiscPO::getDeviceId, id));
        magazineService.remove(new LambdaQueryWrapper<MagazinePO>().eq(MagazinePO::getDeviceId, id));
        driveService.remove(new LambdaQueryWrapper<DrivePO>().eq(DrivePO::getDeviceId, id));
        deviceService.removeById(id);
        log.info("[设备删除] 资源清理完成 | deviceId={}", id);
    }
}
