package org.dxy.cases.port.in.command;

import org.dxy.domain.command.device.HomeDrumCommand;
import org.dxy.domain.model.vo.DeviceResult;

/** 用例接口：转筒归位（维护/复位），同步返回硬件执行结果 */
public interface HomeDrumUseCase {
    DeviceResult execute(HomeDrumCommand command);
}
