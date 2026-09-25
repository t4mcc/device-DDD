package org.dxy.cases.port.in.command;

import org.dxy.domain.command.drive.RetractTrayCommand;

/** 用例接口：直接收回光驱抽片（操作员/维护手动控制） */
public interface RetractTrayUseCase {
    void execute(RetractTrayCommand command);
}
