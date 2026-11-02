package org.dxy.cases.execution;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.move.MoveTaskHandler;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MoveTaskExecutor implements TaskExecutor {

    private final MoveTaskHandler moveTaskHandler;

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.MOVE;
    }

    @Override
    public void execute(Task task) {
        moveTaskHandler.handle(task.getTaskId());
    }
}
