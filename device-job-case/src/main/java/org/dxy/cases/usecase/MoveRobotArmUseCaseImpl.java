package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.MoveRobotArmUseCase;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.robot.MoveRobotArmCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 机械手移动到目标盘匣（操作员/维护手动控制）。
 * <p>机械手是设备子实体，经 {@link Device} 聚合根更新；同步：硬件成功后才更新状态并推事件。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveRobotArmUseCaseImpl implements MoveRobotArmUseCase {

    private static final String ACTION = "机械手移动";

    private final DeviceRepository deviceRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(MoveRobotArmCommand command) {
        if (command.deviceId() == null) {
            return HardwareResults.notFound("缺少设备ID");
        }
        Device device = deviceRepository.load(command.deviceId());
        if (device == null) {
            return HardwareResults.notFound("设备不存在: " + command.deviceId().value());
        }
        Integer layer = command.layer();
        Integer slot = command.slot();
        try {
            device.validateRobotTarget(layer, slot);
        } catch (IllegalArgumentException e) {
            log.warn("[{}] 目标超限 | deviceId={}, layer={}, slot={}, reason={}",
                    ACTION, command.deviceId().value(), layer, slot, e.getMessage());
            return DeviceResult.fail("INVALID_ROBOT_TARGET", e.getMessage());
        }

        CarryTarget target = CarryTarget.toSlot(command.deviceId(), layer, slot);
        DeviceResult result = HardwareResults.ensure(
                deviceExecution.carryMove(command.deviceId(), target), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | deviceId={}, layer={}, slot={}, code={}, message={}",
                    ACTION, command.deviceId().value(), layer, slot, result.getErrorCode(), result.getMessage());
            return result;
        }
        device.robotArriveAt(target);
        deviceRepository.save(device);
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | deviceId={}, layer={}, slot={}", ACTION, command.deviceId().value(), layer, slot);
        return DeviceResult.ok();
    }
}
