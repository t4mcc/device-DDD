package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.service.DeviceStatusQueryService;
import org.dxy.type.vo.DeviceVO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 3D 转筒页快照入口：返回与 WebSocket snapshot 一致的平铺结构。
 * <p>设备页使用 {@link DeviceQueryController} 的层级详情；转筒页依赖全部槽位占用，
 * 因此保留该只读快照接口，避免层级详情为兼容转筒页而内嵌全部槽位。</p>
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/devices")
public class DeviceSnapshotController {

    private final DeviceStatusQueryService queryService;

    /**
     * 设备快照：转筒结构、盘匣槽位占用、光驱与机械手。
     *
     * @param deviceId 设备标识
     * @return 设备快照
     */
    @GetMapping("/{deviceId}/snapshot")
    public R<DeviceVO> snapshot(@PathVariable Long deviceId) {
        DeviceVO status = queryService.getStatus(deviceId);
        return status == null ? R.fail("设备不存在: " + deviceId) : R.ok(status);
    }
}
