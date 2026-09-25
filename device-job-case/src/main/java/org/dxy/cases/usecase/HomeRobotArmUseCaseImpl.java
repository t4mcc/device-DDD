package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.HomeRobotArmUseCase;
import org.dxy.domain.command.robot.HomeRobotArmCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.springframework.stereotype.Component;

/** 机械手归位到安全原点（维护/复位）。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HomeRobotArmUseCaseImpl implements HomeRobotArmUseCase {

    private final RobotArmRepository robotArmRepository;
    private final EventBus eventBus;

    @Override
    public void execute(HomeRobotArmCommand command) {
        RobotArm robot = robotArmRepository.getById(command.robotId());
        robot.home();
        robotArmRepository.save(robot);
        for (DomainEvent event : robot.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[HomeRobotArm] robot homed | robotId={}", command.robotId().value());
    }
}
