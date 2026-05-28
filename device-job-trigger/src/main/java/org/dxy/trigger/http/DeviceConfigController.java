package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.service.DeviceTaskApplicationService;
import org.dxy.application.service.DeviceResourceSyncService;
import org.dxy.type.dto.device.AddDeviceRequest;
import org.dxy.type.dto.device.AddDeviceResult;
import org.dxy.type.dto.device.DeviceResourceSyncRequest;
import org.dxy.type.dto.device.DeviceResourceSyncResult;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/devices")
public class DeviceConfigController {

    private final DeviceResourceSyncService deviceResourceSyncService;
    private final DeviceTaskApplicationService deviceTaskApplicationService;

    @PostMapping
    public R<AddDeviceResult> addDevice(@RequestBody AddDeviceRequest request) {
        try {
            return R.ok(deviceTaskApplicationService.addDevice(request));
        } catch (Exception e) {
            log.error("add device failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/sync-config")
    public R<DeviceResourceSyncResult> syncConfig(@RequestBody DeviceResourceSyncRequest request) {
        try {
            return R.ok(deviceResourceSyncService.sync(request));
        } catch (Exception e) {
            log.error("sync device config failed", e);
            return R.fail(e.getMessage());
        }
    }
}
