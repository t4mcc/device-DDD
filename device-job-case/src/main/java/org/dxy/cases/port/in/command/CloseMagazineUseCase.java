package org.dxy.cases.port.in.command;

import org.dxy.domain.command.magazine.CloseMagazineCommand;

/** 用例接口：直接关闭盘匣（操作员/维护手动控制） */
public interface CloseMagazineUseCase {
    void execute(CloseMagazineCommand command);
}
