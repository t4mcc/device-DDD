package org.dxy.cases.port.in.command;

import org.dxy.domain.command.disc.ConfirmDiscMediaCommand;

/** 用例接口：批量人工确认光盘介质信息。 */
public interface ConfirmDiscMediaUseCase {
    void execute(ConfirmDiscMediaCommand command);
}
