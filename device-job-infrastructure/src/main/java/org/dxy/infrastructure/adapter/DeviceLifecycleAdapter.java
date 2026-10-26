package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DeviceLifecyclePort;
import org.dxy.infrastructure.dao.service.AlarmRecordService;
import org.dxy.infrastructure.dao.service.DeviceService;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.type.po.AlarmPO;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * 设备删除适配器：同一事务清理设备级写侧聚合与告警。
 * <p>历史任务记录保留，不做删除。</p>
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class DeviceLifecycleAdapter implements DeviceLifecyclePort {

    private final DeviceService deviceService;
    private final DriveService driveService;
    private final MagazineService magazineService;
    private final DiscService discService;
    private final AlarmRecordService alarmService;

    @Override
    @Transactional
    public void delete(DeviceId deviceId) {
        Long id = deviceId.value();
        alarmService.remove(new LambdaQueryWrapper<AlarmPO>().eq(AlarmPO::getDeviceId, id));
        discService.remove(new LambdaQueryWrapper<DiscPO>().eq(DiscPO::getDeviceId, id));
        magazineService.remove(new LambdaQueryWrapper<MagazinePO>().eq(MagazinePO::getDeviceId, id));
        driveService.remove(new LambdaQueryWrapper<DrivePO>().eq(DrivePO::getDeviceId, id));
        deviceService.removeById(id);
        log.info("[设备删除] 资源清理完成 | deviceId={}", id);
    }
}
