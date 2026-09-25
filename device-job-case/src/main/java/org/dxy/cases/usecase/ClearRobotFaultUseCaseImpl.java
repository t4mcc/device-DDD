package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.ClearRobotFaultUseCase;
import org.dxy.domain.command.robot.ClearRobotFaultCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.springframework.stereotype.Component;

/** 清除机械手故障（FAULT → IDLE）。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ClearRobotFaultUseCaseImpl implements ClearRobotFaultUseCase {

    private final RobotArmRepository robotArmRepository;
    private final EventBus eventBus;

    @Override
    public void execute(ClearRobotFaultCommand command) {
        RobotArm robot = robotArmRepository.getById(command.robotId());
        robot.clearFault();
        robotArmRepository.save(robot);
        for (DomainEvent event : robot.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[ClearRobotFault] robot fault cleared | robotId={}", command.robotId().value());
    }
}
