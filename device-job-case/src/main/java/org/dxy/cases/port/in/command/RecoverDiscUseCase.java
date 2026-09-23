package org.dxy.cases.port.in.command;

import org.dxy.domain.command.disc.RecoverDiscCommand;

public interface RecoverDiscUseCase {
    void execute(RecoverDiscCommand command);
}
