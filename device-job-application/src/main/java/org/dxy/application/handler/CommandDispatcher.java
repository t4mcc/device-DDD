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

    /**
     * @ description  同步执行执行命令
     * @ param
     * @ return
     * @ date: 2026/3/30 21:54
     * @auther dxy
     */

    public void dispatch(Command command) {
        CommandHandler handler = handlerMap.get(command.getClass().getSimpleName());
        handler.handle(command);
    }


//    public void dispatch(Command command) {
//        eventBus.post(command); // 异步发布
//    }
}
