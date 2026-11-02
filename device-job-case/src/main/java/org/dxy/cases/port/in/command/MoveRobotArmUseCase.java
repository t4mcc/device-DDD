package org.dxy.cases.port.in.command;

import org.dxy.domain.command.robot.MoveRobotArmCommand;
import org.dxy.domain.model.vo.DeviceResult;

/** 用例接口：机械手 Z 轴移动到目标层（操作员/维护手动控制），同步返回硬件执行结果 */
public interface MoveRobotArmUseCase {
    DeviceResult execute(MoveRobotArmCommand command);
}
