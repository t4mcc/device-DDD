package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.RotateDrumUseCase;
import org.dxy.domain.command.device.RotateDrumCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.springframework.stereotype.Component;

/**
 * 直接控制转筒旋转（操作员/维护用）。
 * <p>不抢占任务执行权，仅把目标列转到对准机械手的位置；
 * taskId 为空表示人工手动对位。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RotateDrumUseCaseImpl implements RotateDrumUseCase {

    private final DeviceRepository deviceRepository;
    private final EventBus eventBus;

    @Override
    public void execute(RotateDrumCommand command) {
        DeviceId deviceId = command.deviceId() != null
                ? command.deviceId()
                : DeviceId.builder().value(1L).build();
        Device device = deviceRepository.load(deviceId);
        if (device == null) {
            throw new IllegalStateException("设备不存在: " + deviceId.value());
        }
        device.rotateDrum(command.taskId(), command.targetColumn());
        deviceRepository.save(device);
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[RotateDrum] drum rotated | deviceId={}, toColumn={}",
                deviceId.value(), command.targetColumn());
    }
}
