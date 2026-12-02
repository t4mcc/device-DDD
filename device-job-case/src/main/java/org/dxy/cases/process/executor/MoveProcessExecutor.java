package org.dxy.cases.process.executor;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.move.MoveTaskHandler;
import org.dxy.domain.model.aggregate.Task;
import org.springframework.stereotype.Component;

/**
 * 移盘流程执行器：发布并执行移盘命令，具体设备语义由 MoveTaskHandler 承担。
 */
@Component
@RequiredArgsConstructor
public class MoveProcessExecutor {

    private final MoveTaskHandler moveTaskHandler;

    public void execute(Task task) {
        moveTaskHandler.handle(task.getTaskId());
    }
}
