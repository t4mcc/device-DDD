package org.dxy.app.recovery;

import org.dxy.domain.model.aggregate.ProcessInstance;
import org.dxy.cases.process.ProcessManager;
import org.dxy.domain.port.repository.ProcessRepository;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.id.TaskId;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 启动恢复：process_instance 边界恢复。
 */
class ProcessRecoveryTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();

    @Test
    void resumesRunningProcessInstance() {
        InMemoryProcessRepository processRepository = new InMemoryProcessRepository();
        ProcessStateStore processStore = new ProcessStateStore(processRepository);
        ProcessInstance instance = ProcessInstance.builder()
                .processId(TASK.value())
                .definitionKey("MOVE")
                .currentState("LOCKED")
                .status(ProcessStatus.RUNNING)
                .build();
        processStore.save(instance);
        ProcessManager manager = mock(ProcessManager.class);
        when(manager.supports(instance)).thenReturn(true);

        new ProcessRecovery(processStore, List.of(manager)).recover();

        verify(manager).resume(instance);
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
