package org.dxy.application.handler;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.Command;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class CommandDispatcher {

    private final Map<String, CommandHandler> handlerMap;

    public void dispatch(Command command) {
        CommandHandler handler = handlerMap.get(command.getClass().getSimpleName());
        if (handler != null) {
            handler.handle(command);
        }
    }
}
