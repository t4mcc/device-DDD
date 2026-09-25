package org.dxy.cases.port.in.command;

import org.dxy.domain.command.drive.ClearDriveFaultCommand;

/** 用例接口：清除光驱故障 */
public interface ClearDriveFaultUseCase {
    void execute(ClearDriveFaultCommand command);
}
