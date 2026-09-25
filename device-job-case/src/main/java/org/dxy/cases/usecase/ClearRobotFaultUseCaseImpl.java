package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.ClearRobotFaultUseCase;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.robot.ClearRobotFaultCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 清除机械手故障（FAULT → IDLE）。
 * <p>同步：硬件清障成功后才更新聚合状态并推事件。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ClearRobotFaultUseCaseImpl implements ClearRobotFaultUseCase {

    private static final String ACTION = "清除机械手故障";

    private final RobotArmRepository robotArmRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(ClearRobotFaultCommand command) {
        RobotArm robot = robotArmRepository.getById(command.robotId());
        if (robot == null) {
            return HardwareResults.notFound("机械手不存在: " + command.robotId().value());
        }
        DeviceResult result = HardwareResults.ensure(deviceExecution.clearRobotFault(command.robotId()), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | robotId={}, code={}, message={}",
                    ACTION, command.robotId().value(), result.getErrorCode(), result.getMessage());
            return result;
        }
        robot.clearFault();
        robotArmRepository.save(robot);
        for (DomainEvent event : robot.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | robotId={}", ACTION, command.robotId().value());
        return DeviceResult.ok();
    }
}
