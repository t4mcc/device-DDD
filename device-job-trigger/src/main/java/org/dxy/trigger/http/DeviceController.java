package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.RegisterDeviceUseCase;
import org.dxy.cases.port.in.command.SetDeviceActivatedUseCase;
import org.dxy.domain.command.device.RegisterDeviceCommand;
import org.dxy.domain.command.device.SetDeviceActivatedCommand;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.infrastructure.service.DeviceStatusQueryService;
import org.dxy.type.dto.device.ActivateDeviceRequest;
import org.dxy.type.dto.device.RegisterDeviceRequest;
import org.dxy.type.vo.DeviceStatusVO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;

/**
 * 设备注册与激活。设备控制动作统一走任务接口。
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/devices")
public class DeviceController {

    private final RegisterDeviceUseCase registerDeviceUseCase;
    private final SetDeviceActivatedUseCase setDeviceActivatedUseCase;
    private final DeviceStatusQueryService queryService;

    @PostMapping("/register")
    public R<DeviceStatusVO> register(@RequestBody RegisterDeviceRequest request) {
        log.info("[注册设备] 请求={}", request);
        try {
            DeviceId deviceId = request.deviceId() != null
                    ? DeviceId.builder().value(request.deviceId()).build() : null;
            registerDeviceUseCase.execute(RegisterDeviceCommand.builder()
                    .deviceId(deviceId)
                    .ip(request.ip())
                    .port(request.port())
                    .build());
            Long id = deviceId != null ? deviceId.value() : 1L;
            DeviceStatusVO status = queryService.getStatus(id);
            log.info("[注册设备] 完成 | 设备ID={}", id);
            return R.ok(status);
        } catch (Exception e) {
            log.error("[注册设备] 失败 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    @PostMapping("/activate")
    public R<Void> activate(@RequestBody ActivateDeviceRequest request) {
        log.info("[设备激活] 请求={}", request);
        try {
            setDeviceActivatedUseCase.execute(SetDeviceActivatedCommand.builder()
                    .deviceId(request.deviceId() != null ? DeviceId.builder().value(request.deviceId()).build() : null)
                    .activated(request.activated() != null && request.activated())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("[设备激活] 失败 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }
}
