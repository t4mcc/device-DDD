package org.dxy.cases.process.executor;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.move.MoveTaskHandler;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.process.Process;
import org.dxy.domain.service.DiscMoveResult;
import org.springframework.stereotype.Component;

/**
 * 移盘流程执行器：把已持久化的移盘流程交给处理器执行，不决定任务终态。
 */
@Component
@RequiredArgsConstructor
public class MoveProcessExecutor {

    private final MoveTaskHandler moveTaskHandler;

    public DiscMoveResult execute(Task task, Process process) {
        return moveTaskHandler.handle(task, process);
    }
}
