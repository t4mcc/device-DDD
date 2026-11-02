package org.dxy.cases.execution;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.context.TaskExecutionContextFactory;
import org.dxy.cases.process.migrate.MigrateProcessManager;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MigrateTaskExecutor implements TaskExecutor {

    private final MigrateProcessManager processManager;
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
