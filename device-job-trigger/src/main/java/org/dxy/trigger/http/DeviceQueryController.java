package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.QueryDeviceUseCase;
import org.dxy.type.dto.CommonDto;
import org.dxy.type.vo.R;
import org.dxy.type.vo.device.DeviceDetailVO;
import org.dxy.type.vo.device.DeviceSummaryVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 设备查询 HTTP 入口：只读，不改变设备状态、不发布设备命令。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/devices")
public class DeviceQueryController {

    private final QueryDeviceUseCase queryDeviceUseCase;

    /**
     * 设备列表：标识、名称、型号与连接状态。
     *
     * @return 设备列表
     */
    @GetMapping
    public R<List<DeviceSummaryVO>> listDevices() {
        CommonDto<List<DeviceSummaryVO>> result = queryDeviceUseCase.listDevices();
        return result.success() ? R.ok(result.data()) : R.fail(result.msg());
    }

    /**
     * 设备详情：列 → 层 → 盘匣，以及光驱、机械手。
     *
     * @param deviceId 设备标识
     * @return 设备详情
     */
    @GetMapping("/{deviceId}")
    public R<DeviceDetailVO> getDeviceDetail(@PathVariable long deviceId) {
        CommonDto<DeviceDetailVO> result = queryDeviceUseCase.getDeviceDetail(deviceId);
        return result.success() ? R.ok(result.data()) : R.fail(result.msg());
    }
}
