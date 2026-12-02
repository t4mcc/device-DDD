package org.dxy.cases.scheduling.strategy;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.execution.CleanTaskExecutor;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CleanTaskStrategy implements TaskExecutionStrategy {

    private final CleanTaskExecutor cleanTaskExecutor;

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.CLEAN;
    }

    @Override
    public void execute(Task task) {
        cleanTaskExecutor.execute(task);
    }
}
