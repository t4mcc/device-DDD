package org.dxy.cases.port.in.command;

import org.dxy.domain.command.robot.PlaceDiscManualCommand;
import org.dxy.domain.model.vo.DeviceResult;

/** 用例接口：机械手放置当前携带的光盘（交盘到光驱 / 归还盘匣），同步返回硬件执行结果 */
public interface PlaceDiscManualUseCase {
    DeviceResult execute(PlaceDiscManualCommand command);
}
