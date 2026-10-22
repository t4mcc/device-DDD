package org.dxy.app.recovery;

import org.dxy.cases.process.ProcessInstance;
import org.dxy.cases.process.ProcessRepository;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.cases.process.ProcessStatus;
import org.dxy.cases.process.move.MoveProcessManager;
import org.dxy.cases.saga.SagaState;
import org.dxy.cases.saga.SagaStateRepository;
import org.dxy.cases.saga.SagaStateStore;
import org.dxy.cases.saga.SagaStatus;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * 启动恢复：process_instance 边界恢复；legacy MOVE saga_state 转人工。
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
        MoveProcessManager manager = mock(MoveProcessManager.class);

        new ProcessRecovery(processStore, manager, emptySagaStore()).recover();

        verify(manager).resume(instance);
    }

    @Test
    void marksLegacyRunningMoveSagaStateManual() {
        SagaStateStore sagaStore = new SagaStateStore(new InMemorySagaStateRepository());
        SagaState legacy = SagaState.builder()
                .taskId(TASK)
                .taskType(TaskType.MOVE)
                .status(SagaStatus.RUNNING)
                .build();
        sagaStore.save(legacy);

        ProcessStateStore processStore = new ProcessStateStore(new InMemoryProcessRepository());
        new ProcessRecovery(processStore, mock(MoveProcessManager.class), sagaStore).recover();

        assertEquals(SagaStatus.MANUAL_REQUIRED, sagaStore.get(TASK).getStatus());
    }

    private SagaStateStore emptySagaStore() {
        return new SagaStateStore(new InMemorySagaStateRepository());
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

    private static class InMemorySagaStateRepository implements SagaStateRepository {
        private final Map<Long, SagaState> states = new HashMap<>();

        public void save(SagaState state) { states.put(state.getTaskId().value(), state); }
        public SagaState load(TaskId taskId) { return taskId == null ? null : states.get(taskId.value()); }
        public void delete(TaskId taskId) { if (taskId != null) states.remove(taskId.value()); }
        public List<SagaState> findRunning() {
            return states.values().stream().filter(s -> s.getStatus() == SagaStatus.RUNNING).toList();
        }
    }
}
