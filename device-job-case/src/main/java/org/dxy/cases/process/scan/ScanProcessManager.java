package org.dxy.cases.process.scan;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.cases.process.AbstractTaskProcessManager;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.domain.event.exec.ScanCompletedEvent;
import org.dxy.domain.event.exec.ScanFailedEvent;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

/** SCAN 独立 Process Manager。 */
@Component
public class ScanProcessManager extends AbstractTaskProcessManager {

    public ScanProcessManager(ProcessStateStore stateStore,
                              TaskTerminationPolicy terminationPolicy,
                              EventBus eventBus,
                              ScanProcessDefinition definition,
                              TaskRepository taskRepository) {
        super(stateStore, terminationPolicy, eventBus, definition, taskRepository);
    }

    @Subscribe
    public void on(ScanCompletedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(ScanFailedEvent event) {
        failByTask(event.taskId(), event.errorCode(), event.reason());
    }
}
