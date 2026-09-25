package org.dxy.cases.port.in.command;

import org.dxy.domain.command.magazine.CloseMagazineCommand;
import org.dxy.type.dto.DeviceResult;

/** 用例接口：直接关闭盘匣（操作员/维护手动控制），同步返回硬件执行结果 */
public interface CloseMagazineUseCase {
    DeviceResult execute(CloseMagazineCommand command);
}
