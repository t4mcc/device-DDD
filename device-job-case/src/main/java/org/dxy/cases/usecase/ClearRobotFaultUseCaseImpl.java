package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.ClearRobotFaultUseCase;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.robot.ClearRobotFaultCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.model.vo.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 清除机械手故障（FAULT → IDLE）。
 * <p>机械手是设备子实体，清障经 {@link Device} 聚合根完成；同步：硬件成功后才更新状态并推事件。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ClearRobotFaultUseCaseImpl implements ClearRobotFaultUseCase {

    private static final String ACTION = "清除机械手故障";

    private final DeviceRepository deviceRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(ClearRobotFaultCommand command) {
        if (command.deviceId() == null) {
            return HardwareResults.notFound("缺少设备ID");
        }
        Device device = deviceRepository.getById(command.deviceId());
        if (device == null) {
            return HardwareResults.notFound("设备不存在: " + command.deviceId().value());
        }
        DeviceResult result = HardwareResults.ensure(deviceExecution.clearRobotFault(command.deviceId()), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | deviceId={}, code={}, message={}",
                    ACTION, command.deviceId().value(), result.getErrorCode(), result.getMessage());
            return result;
        }
        device.clearRobotFault();
        deviceRepository.save(device);
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | deviceId={}", ACTION, command.deviceId().value());
        return DeviceResult.ok();
    }
}
