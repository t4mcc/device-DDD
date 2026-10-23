package org.dxy.cases.process;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.cases.process.burn.BurnProcessActions;
import org.dxy.cases.process.burn.BurnProcessDefinition;
import org.dxy.cases.process.burn.BurnProcessManager;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;

/** 多 PM 共享 EventBus：非本类型事件不得推进其他 PM 的实例。 */
class ProcessManagerIsolationTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();

    @Test
    void burnManagerIgnoresScanInstance() {
        InMemoryProcessRepository repository = new InMemoryProcessRepository();
        ProcessStateStore store = new ProcessStateStore(repository);
        BurnProcessDefinition definition = new BurnProcessDefinition(mock(BurnProcessActions.class));
        BurnProcessManager manager = new BurnProcessManager(store, mock(TaskTerminationPolicy.class),
                new EventBus(), definition, mock(TaskRepository.class));
        ProcessInstance instance = ProcessInstance.builder()
                .processId(TASK.value())
                .definitionKey("SCAN")
                .currentState("SOURCE_ROTATED")
                .inFlightAction("OPEN_SOURCE")
                .status(ProcessStatus.RUNNING)
                .context(new HashMap<>())
                .build();
        store.save(instance);

        assertFalse(manager.supports(instance));
        manager.on(DeviceLockAcquiredEvent.builder().taskId(TASK).build());
        manager.on(BurnCompletedEvent.builder().taskId(TASK).build());

        ProcessInstance after = store.get(TASK.value());
        assertEquals(ProcessStatus.RUNNING, after.getStatus());
        assertEquals("SOURCE_ROTATED", after.getCurrentState());
        assertEquals("OPEN_SOURCE", after.getInFlightAction());
    }

    private static class InMemoryProcessRepository implements ProcessRepository {
        private final Map<Long, ProcessInstance> instances = new HashMap<>();

        public void save(ProcessInstance instance) { instances.put(instance.getProcessId(), instance); }
        public ProcessInstance load(Long processId) { return instances.get(processId); }
        public void delete(Long processId) { instances.remove(processId); }
        public List<ProcessInstance> findRunning() {
            return instances.values().stream().filter(i -> i.getStatus() == ProcessStatus.RUNNING).toList();
        }
    }
}
