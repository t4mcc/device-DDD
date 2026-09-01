package org.dxy.application.handler;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.Command;
import org.springframework.stereotype.Component;

import java.util.Map;

import lombok.extern.slf4j.Slf4j;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class CommandDispatcher {

    private final Map<String, CommandHandler> handlerMap;

    public void dispatch(Command command) {
        String commandName = command.getClass().getSimpleName();

        CommandHandler handler = handlerMap.get(commandName);

        if (handler == null) {
            log.warn("未找到命令处理器: {}", commandName);
            return;
        }

        try {
            log.info("执行命令: {}", commandName);

            handler.handle(command);

        } catch (Exception e) {
            log.error("命令执行失败: {}", commandName, e);
            throw e;
        }
    }
}