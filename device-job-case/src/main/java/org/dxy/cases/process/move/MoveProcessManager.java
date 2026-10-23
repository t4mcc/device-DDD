package org.dxy.cases.process.move;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.cases.process.AbstractTaskProcessManager;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

/** MOVE 独立 Process Manager。 */
@Component
public class MoveProcessManager extends AbstractTaskProcessManager {

    public MoveProcessManager(ProcessStateStore stateStore,
                              TaskTerminationPolicy terminationPolicy,
                              EventBus eventBus,
                              MoveProcessDefinition definition,
                              TaskRepository taskRepository) {
        super(stateStore, terminationPolicy, eventBus, definition, taskRepository);
    }
}
