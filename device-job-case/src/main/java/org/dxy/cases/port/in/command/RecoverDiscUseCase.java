package org.dxy.cases.port.in.command;

import org.dxy.domain.command.disc.RecoverDiscCommand;

/**
 * 用例接口：人工恢复异常光盘
 */
public interface RecoverDiscUseCase {
    void execute(RecoverDiscCommand command);
}
