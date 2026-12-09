package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.RotateDrumUseCase;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.device.RotateDrumCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.model.vo.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 直接控制转筒旋转（操作员/维护用）。
 * <p>同步：先把转筒转到目标列，硬件成功后才更新聚合状态并推事件。
 * 不抢占任务执行权；taskId 为空表示人工手动对位。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RotateDrumUseCaseImpl implements RotateDrumUseCase {

    private static final String ACTION = "转筒旋转";

    private final DeviceRepository deviceRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(RotateDrumCommand command) {
        DeviceId deviceId = command.deviceId();
        if (deviceId == null) {
            return HardwareResults.notFound("缺少设备ID");
        }
        Device device = deviceRepository.getById(deviceId);
        if (device == null) {
            return HardwareResults.notFound("设备不存在: " + deviceId.value());
        }
        Integer targetColumn;
        try {
            targetColumn = device.resolveDrumColumn(command.targetColumn());
        } catch (IllegalArgumentException e) {
            return DeviceResult.fail("INVALID_COLUMN", e.getMessage());
        }
        DeviceResult result = HardwareResults.ensure(deviceExecution.rotateDrum(deviceId, targetColumn), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | deviceId={}, toColumn={}, code={}, message={}",
                    ACTION, deviceId.value(), command.targetColumn(), result.getErrorCode(), result.getMessage());
            return result;
        }
        device.rotateDrum(command.taskId(), command.targetColumn());
        deviceRepository.save(device);
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | deviceId={}, toColumn={}", ACTION, deviceId.value(), command.targetColumn());
        return DeviceResult.ok();
    }
}
