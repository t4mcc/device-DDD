package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.in.command.AddDeviceUseCase;
import org.dxy.application.port.in.command.CreateTaskUseCase;
import org.dxy.application.port.in.command.SyncDeviceResourceUseCase;
import org.dxy.infrastructure.service.DeviceQueryService;
import org.dxy.type.dto.device.AddDeviceRequest;
import org.dxy.type.dto.device.AddDeviceResult;
import org.dxy.type.dto.device.CreateTaskRequest;
import org.dxy.type.dto.device.CreateTaskResult;
import org.dxy.type.dto.device.DeviceResourceSyncRequest;
import org.dxy.type.dto.device.DeviceResourceSyncResult;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.RobotPO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/devices")
public class DeviceController {

    private final SyncDeviceResourceUseCase syncDeviceResourceUseCase;
    private final AddDeviceUseCase addDeviceUseCase;
    private final CreateTaskUseCase createTaskUseCase;
    private final DeviceQueryService deviceQueryService;

    @GetMapping
    public R<List<DevicePO>> listDevices() {
        return R.ok(deviceQueryService.listDevices());
    }

    @GetMapping("/{deviceId}/drives")
    public R<List<DrivePO>> listDrives(@PathVariable Long deviceId) {
        return R.ok(deviceQueryService.listDrivesByDeviceId(deviceId));
    }

    @GetMapping("/{deviceId}/magazines")
    public R<List<MagazinePO>> listMagazines(@PathVariable Long deviceId) {
        return R.ok(deviceQueryService.listMagazinesByDeviceId(deviceId));
    }

    @GetMapping("/{deviceId}/discs")
    public R<List<DiscPO>> listDiscs(@PathVariable Long deviceId) {
        return R.ok(deviceQueryService.listDiscsByDeviceId(deviceId));
    }

    @GetMapping("/{deviceId}/robots")
    public R<List<RobotPO>> listRobots(@PathVariable Long deviceId) {
        return R.ok(deviceQueryService.listRobotsByDeviceId(deviceId));
    }

    @PostMapping
    public R<AddDeviceResult> addDevice(@RequestBody AddDeviceRequest request) {
        try {
            return R.ok(addDeviceUseCase.execute(request));
        } catch (Exception e) {
            log.error("add device failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/sync-config")
    public R<DeviceResourceSyncResult> syncConfig(@RequestBody DeviceResourceSyncRequest request) {
        try {
            return R.ok(syncDeviceResourceUseCase.execute(request));
        } catch (Exception e) {
            log.error("sync device config failed", e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/tasks")
    public R<CreateTaskResult> createTask(@RequestBody CreateTaskRequest request) {
        try {
            return R.ok(createTaskUseCase.execute(request));
        } catch (Exception e) {
            log.error("create task failed", e);
            return R.fail(e.getMessage());
        }
    }
}
