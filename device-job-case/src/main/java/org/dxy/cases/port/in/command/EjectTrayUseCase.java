package org.dxy.cases.port.in.command;

import org.dxy.domain.command.drive.EjectTrayCommand;
import org.dxy.domain.model.vo.DeviceResult;

/** 用例接口：直接弹出光驱抽片（操作员/维护手动控制），同步返回硬件执行结果 */
public interface EjectTrayUseCase {
    DeviceResult execute(EjectTrayCommand command);
}
