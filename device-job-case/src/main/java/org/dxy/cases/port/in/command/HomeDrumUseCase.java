package org.dxy.cases.port.in.command;

import org.dxy.domain.command.device.HomeDrumCommand;

/** 用例接口：转筒归位（维护/复位） */
public interface HomeDrumUseCase {
    void execute(HomeDrumCommand command);
}
