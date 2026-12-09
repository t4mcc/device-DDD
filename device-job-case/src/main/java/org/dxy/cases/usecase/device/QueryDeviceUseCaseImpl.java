package org.dxy.cases.usecase.device;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.QueryDeviceUseCase;
import org.dxy.cases.port.out.DeviceQueryPort;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.type.dto.CommonDto;
import org.dxy.type.vo.device.DeviceDetailVO;
import org.dxy.type.vo.device.DeviceSlotVO;
import org.dxy.type.vo.device.DeviceSummaryVO;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 设备查询实现：设备不存在或标识非法时返回用户可读的失败原因。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QueryDeviceUseCaseImpl implements QueryDeviceUseCase {

    private final DeviceQueryPort deviceQueryPort;

    @Override
    public CommonDto<List<DeviceSummaryVO>> listDevices() {
        return CommonDto.ok(deviceQueryPort.listDevices(), null);
    }

    @Override
    public CommonDto<DeviceDetailVO> getDeviceDetail(long deviceId) {
        if (deviceId <= 0) {
            return CommonDto.fail("设备标识不正确，请刷新设备列表后重试");
        }
        return deviceQueryPort.getDeviceDetail(DeviceId.builder().value(deviceId).build())
                .map(detail -> CommonDto.ok(detail, null))
                .orElseGet(() -> CommonDto.fail("设备不存在，请刷新设备列表后重试"));
    }

    @Override
    public CommonDto<List<DeviceSlotVO>> listMagazineSlots(String magazineId) {
        long parsed;
        try {
            parsed = Long.parseLong(magazineId);
        } catch (NumberFormatException e) {
            return CommonDto.fail("盘匣标识不正确，请刷新设备后重试");
        }
        if (parsed <= 0) {
            return CommonDto.fail("盘匣标识不正确，请刷新设备后重试");
        }
        return deviceQueryPort.listMagazineSlots(parsed)
                .map(slots -> CommonDto.ok(slots, null))
                .orElseGet(() -> CommonDto.fail("盘匣不存在，请刷新设备后重试"));
    }
}
