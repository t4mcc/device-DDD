package org.dxy.cases.port.in.command;

import org.dxy.domain.command.drive.EjectTrayCommand;

/** 用例接口：直接弹出光驱抽片（操作员/维护手动控制） */
public interface EjectTrayUseCase {
    void execute(EjectTrayCommand command);
}
