package org.dxy.cases.port.in.command;

import org.dxy.domain.command.robot.HomeRobotArmCommand;

/** 用例接口：机械手归位（维护/复位） */
public interface HomeRobotArmUseCase {
    void execute(HomeRobotArmCommand command);
}
