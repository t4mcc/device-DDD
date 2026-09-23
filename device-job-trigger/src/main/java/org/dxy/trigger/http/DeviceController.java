package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.RegisterDeviceUseCase;
import org.dxy.domain.command.device.RegisterDeviceCommand;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/devices")
public class DeviceController {

    private final RegisterDeviceUseCase registerDeviceUseCase;

    @PostMapping
    public R<Void> register(@RequestBody RegisterDeviceRequest request) {
        try {
            RegisterDeviceCommand command = RegisterDeviceCommand.builder()
                    .deviceId(request.deviceId() != null ? DeviceId.builder().value(request.deviceId()).build() : null)
                    .ip(request.ip())
                    .port(request.port())
                    .build();
            registerDeviceUseCase.execute(command);
            return R.ok();
        } catch (Exception e) {
            log.error("register device failed", e);
            return R.fail(e.getMessage());
        }
    }

    public record RegisterDeviceRequest(Long deviceId, String ip, Integer port) {
    }
}
