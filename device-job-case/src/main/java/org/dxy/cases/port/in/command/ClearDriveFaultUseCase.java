package org.dxy.cases.port.in.command;

import org.dxy.domain.command.drive.ClearDriveFaultCommand;
import org.dxy.domain.model.vo.DeviceResult;

/** 用例接口：清除光驱故障（操作员/维护手动控制），同步返回硬件执行结果 */
public interface ClearDriveFaultUseCase {
    DeviceResult execute(ClearDriveFaultCommand command);
}
