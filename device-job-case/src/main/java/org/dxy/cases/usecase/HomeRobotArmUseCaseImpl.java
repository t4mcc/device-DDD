package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.HomeRobotArmUseCase;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.robot.HomeRobotArmCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 机械手归位（安全原点，维护/复位用）。
 * <p>同步：硬件成功后才更新机械手状态并推事件。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HomeRobotArmUseCaseImpl implements HomeRobotArmUseCase {

    private static final String ACTION = "机械手归位";

    private final RobotArmRepository robotArmRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(HomeRobotArmCommand command) {
        RobotArm robot = robotArmRepository.getById(command.robotId());
        if (robot == null) {
            return HardwareResults.notFound("机械手不存在: " + command.robotId().value());
        }
        DeviceResult result = HardwareResults.ensure(deviceExecution.homeRobotArm(command.robotId()), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | robotId={}, code={}, message={}",
                    ACTION, command.robotId().value(), result.getErrorCode(), result.getMessage());
            return result;
        }
        robot.home();
        robotArmRepository.save(robot);
        for (DomainEvent event : robot.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | robotId={}", ACTION, command.robotId().value());
        return DeviceResult.ok();
    }
}
