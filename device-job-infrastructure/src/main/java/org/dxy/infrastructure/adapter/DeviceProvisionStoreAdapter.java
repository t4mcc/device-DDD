package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.DeviceComposition;
import org.dxy.domain.port.repository.DeviceProvisionStore;
import org.dxy.infrastructure.converter.DeviceConverter;
import org.dxy.infrastructure.converter.DiscConverter;
import org.dxy.infrastructure.converter.DriveConverter;
import org.dxy.infrastructure.converter.MagazineConverter;
import org.dxy.infrastructure.dao.service.DeviceService;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.MagazinePO;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * 设备建档存储适配器：plan → PO → 批量 DAO 保存。
 * <p>不创建领域对象、不计算布局，也不决定是否重复播种。</p>
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class DeviceProvisionStoreAdapter implements DeviceProvisionStore {

    private static final int BATCH_SIZE = 500;

    private final DeviceService deviceService;
    private final DriveService driveService;
    private final MagazineService magazineService;
    private final DiscService discService;
    private final DeviceConverter deviceConverter;
    private final DriveConverter driveConverter;
    private final MagazineConverter magazineConverter;
    private final DiscConverter discConverter;

    @Override
    @Transactional
    public void save(DeviceComposition plan, String deviceName) {
        DevicePO devicePO = deviceConverter.toPO(plan.device());
        devicePO.setDeviceName(deviceName);
        deviceService.saveOrUpdate(devicePO);

        if (!plan.drives().isEmpty()) {
            driveService.saveBatch(plan.drives().stream().map(driveConverter::toPO).toList(), BATCH_SIZE);
        }
        if (!plan.magazines().isEmpty()) {
            magazineService.saveBatch(plan.magazines().stream().map(magazineConverter::toPO).toList(), BATCH_SIZE);
        }
        if (!plan.discs().isEmpty()) {
            discService.saveBatch(plan.discs().stream().map(discConverter::toPO).toList(), BATCH_SIZE);
        }
        log.info("[设备建档存储] 完成 | deviceId={}, drives={}, magazines={}, discs={}",
                plan.device().getDeviceId().value(), plan.drives().size(),
                plan.magazines().size(), plan.discs().size());
    }

    @Override
    public boolean hasResources(org.dxy.domain.model.vo.id.DeviceId deviceId) {
        return magazineService.count(
                new LambdaQueryWrapper<MagazinePO>().eq(MagazinePO::getDeviceId, deviceId.value())) > 0;
    }
}
