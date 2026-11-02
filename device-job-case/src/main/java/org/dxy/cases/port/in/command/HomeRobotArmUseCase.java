package org.dxy.cases.port.in.command;

import org.dxy.domain.command.robot.HomeRobotArmCommand;
import org.dxy.domain.model.vo.DeviceResult;

/** 用例接口：机械手归位（维护/复位），同步返回硬件执行结果 */
public interface HomeRobotArmUseCase {
    DeviceResult execute(HomeRobotArmCommand command);
}
