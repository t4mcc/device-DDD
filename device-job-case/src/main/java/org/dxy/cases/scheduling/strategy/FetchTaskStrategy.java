package org.dxy.cases.scheduling.strategy;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.context.TaskExecutionContextFactory;
import org.dxy.cases.process.manager.FetchProcessManager;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FetchTaskStrategy implements TaskExecutionStrategy {

    private final FetchProcessManager processManager;
    private final TaskExecutionContextFactory contextFactory;

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.MIGRATE;
    }

    @Override
    public void execute(Task task) {
        processManager.start(contextFactory.build(task));
    }
}
