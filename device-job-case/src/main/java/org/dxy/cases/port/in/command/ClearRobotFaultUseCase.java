package org.dxy.cases.port.in.command;

import org.dxy.domain.command.robot.ClearRobotFaultCommand;

/** 用例接口：清除机械手故障 */
public interface ClearRobotFaultUseCase {
    void execute(ClearRobotFaultCommand command);
}
