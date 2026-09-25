package org.dxy.cases.port.in.command;

import org.dxy.domain.command.device.RotateDrumCommand;

/** 用例接口：直接控制转筒旋转（操作员/维护手动对位） */
public interface RotateDrumUseCase {
    void execute(RotateDrumCommand command);
}
