package org.dxy.cases.port.in.command;

import org.dxy.domain.command.robot.ClearRobotFaultCommand;
import org.dxy.domain.model.vo.DeviceResult;

/** 用例接口：清除机械手故障（操作员/维护手动控制），同步返回硬件执行结果 */
public interface ClearRobotFaultUseCase {
    DeviceResult execute(ClearRobotFaultCommand command);
}
