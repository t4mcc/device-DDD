package org.dxy.application.handler;

public interface CommandHandler<C> {
    void handle(C command);
}
