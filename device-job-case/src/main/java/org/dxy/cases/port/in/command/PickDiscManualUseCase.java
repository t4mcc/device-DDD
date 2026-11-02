package org.dxy.cases.port.in.command;

import org.dxy.domain.command.robot.PickDiscManualCommand;
import org.dxy.domain.model.vo.DeviceResult;

/** 用例接口：机械手从指定列/层抓取光盘（操作员/维护手动控制），同步返回硬件执行结果 */
public interface PickDiscManualUseCase {
    DeviceResult execute(PickDiscManualCommand command);
}
