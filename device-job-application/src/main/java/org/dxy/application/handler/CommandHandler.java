package org.dxy.application.handler;

import org.dxy.domain.command.Command;

public interface CommandHandler<T extends Command> {
    void handle(T command);
}