package org.dxy.cases.port.in.command;

import org.dxy.domain.command.magazine.OpenMagazineCommand;
import org.dxy.domain.model.vo.DeviceResult;

/** 用例接口：直接拉开盘匣（操作员/维护手动控制），同步返回硬件执行结果 */
public interface OpenMagazineUseCase {
    DeviceResult execute(OpenMagazineCommand command);
}
