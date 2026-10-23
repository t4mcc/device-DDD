package org.dxy.cases.process.burn;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.cases.process.AbstractTaskProcessManager;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.event.exec.BurnFailedEvent;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

/** BURN 独立 Process Manager。 */
@Component
public class BurnProcessManager extends AbstractTaskProcessManager {

    public BurnProcessManager(ProcessStateStore stateStore,
                              TaskTerminationPolicy terminationPolicy,
                              EventBus eventBus,
                              BurnProcessDefinition definition,
                              TaskRepository taskRepository) {
        super(stateStore, terminationPolicy, eventBus, definition, taskRepository);
    }

    @Subscribe
    public void on(BurnCompletedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(BurnFailedEvent event) {
        failByTask(event.taskId(), event.errorCode(), event.reason());
    }
}
