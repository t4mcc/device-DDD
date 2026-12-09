package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.HomeRobotArmUseCase;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.robot.HomeRobotArmCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.model.vo.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 机械手归位（安全原点，维护/复位用）。
 * <p>机械手是设备子实体，归位经 {@link Device} 聚合根完成；同步：硬件成功后才更新状态并推事件。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HomeRobotArmUseCaseImpl implements HomeRobotArmUseCase {

    private static final String ACTION = "机械手归位";

    private final DeviceRepository deviceRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(HomeRobotArmCommand command) {
        if (command.deviceId() == null) {
            return HardwareResults.notFound("缺少设备ID");
        }
        Device device = deviceRepository.getById(command.deviceId());
        if (device == null) {
            return HardwareResults.notFound("设备不存在: " + command.deviceId().value());
        }
        try {
            device.validateHomeRobotArm();
        } catch (IllegalStateException e) {
            return DeviceResult.fail("ROBOT_NOT_HOMEABLE", e.getMessage());
        }
        DeviceResult result = HardwareResults.ensure(deviceExecution.homeRobotArm(command.deviceId()), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | deviceId={}, code={}, message={}",
                    ACTION, command.deviceId().value(), result.getErrorCode(), result.getMessage());
            return result;
        }
        device.homeRobotArm();
        deviceRepository.save(device);
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | deviceId={}", ACTION, command.deviceId().value());
        return DeviceResult.ok();
    }
}
