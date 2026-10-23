package org.dxy.cases.process.migrate;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.cases.process.AbstractTaskProcessManager;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.domain.event.exec.MigrationCompletedEvent;
import org.dxy.domain.event.exec.MigrationFailedEvent;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

/** MIGRATE 独立 Process Manager。 */
@Component
public class MigrateProcessManager extends AbstractTaskProcessManager {

    public MigrateProcessManager(ProcessStateStore stateStore,
                                 TaskTerminationPolicy terminationPolicy,
                                 EventBus eventBus,
                                 MigrateProcessDefinition definition,
                                 TaskRepository taskRepository) {
        super(stateStore, terminationPolicy, eventBus, definition, taskRepository);
    }

    @Subscribe
    public void on(MigrationCompletedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(MigrationFailedEvent event) {
        failByTask(event.taskId(), event.errorCode(), event.reason());
    }
}
