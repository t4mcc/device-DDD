package org.dxy.application.handler;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.Command;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/25 23:36
 */
@Component
@RequiredArgsConstructor
public class CommandDispatcher {
    private final Map<String, CommandHandler> handlerMap;

    public void dispatch(Command command) {
        CommandHandler handler = handlerMap.get(command.getClass().getSimpleName());
        handler.handle(command);
    }
}
