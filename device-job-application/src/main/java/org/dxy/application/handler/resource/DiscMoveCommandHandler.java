package org.dxy.application.handler.resource;

import lombok.RequiredArgsConstructor;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.resource.DiscMoveCommand;
import org.springframework.stereotype.Service;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/2/23 11:24
 */
@Service
@RequiredArgsConstructor
public class DiscMoveCommandHandler implements CommandHandler<DiscMoveCommand> {

    @Override
    public void handle(DiscMoveCommand command) {

    }
}
