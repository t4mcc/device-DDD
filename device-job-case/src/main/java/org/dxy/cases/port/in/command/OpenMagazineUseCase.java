package org.dxy.cases.port.in.command;

import org.dxy.domain.command.magazine.OpenMagazineCommand;

/** 用例接口：直接拉开盘匣（操作员/维护手动控制） */
public interface OpenMagazineUseCase {
    void execute(OpenMagazineCommand command);
}
