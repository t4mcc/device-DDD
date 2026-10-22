package org.dxy.cases.process;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.TaskType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

/**
 * 统一入口：按 TaskType 选择定义，未知类型拒绝。
 */
class TaskProcessManagerRoutingTest {

    @Test
    void routesByTaskTypeAndRejectsUnknownType() {
        TestDefinition moveDefinition = new TestDefinition(TaskType.MOVE);
        ProcessDefinitionRegistry registry = new ProcessDefinitionRegistry(List.of(moveDefinition));
        ProcessStateStore store = new ProcessStateStore(new InMemoryProcessRepository());
        TaskRepository taskRepository = mock(TaskRepository.class);
        TaskProcessManager manager = new TaskProcessManager(
                store, mock(CompensationPolicy.class), new EventBus(), registry, taskRepository);

        TaskId taskId = TaskId.builder().value(100L).build();
        manager.start(ProcessStartContext.builder()
                .taskId(taskId).taskType(TaskType.MOVE).deviceId(null).build());
        assertNotNull(store.get(taskId.value()), "MOVE 应创建流程实例");

        assertThrows(IllegalArgumentException.class, () -> manager.start(ProcessStartContext.builder()
                .taskId(TaskId.builder().value(101L).build())
                .taskType(TaskType.BURN).build()));
    }

    private static class TestDefinition implements ProcessDefinition {
        private final TaskType taskType;

        TestDefinition(TaskType taskType) {
            this.taskType = taskType;
        }

        public String key() { return "TEST"; }
        public java.util.Set<TaskType> taskTypes() { return java.util.Set.of(taskType); }
        public String initialState() { return "WAIT"; }
        public String nextState(String currentState, String eventType) { return null; }
        public String actionFor(String currentState, ProcessContext context) { return "NOOP"; }
        public boolean isTerminal(String currentState) { return false; }
        public boolean isCompletionAction(String action) { return false; }
        public boolean isCompensable(String action) { return false; }
        public void execute(String action, ProcessContext context) { }
    }

    private static class InMemoryProcessRepository implements ProcessRepository {
        private final Map<Long, ProcessInstance> instances = new java.util.HashMap<>();

        public void save(ProcessInstance instance) { instances.put(instance.getProcessId(), instance); }
        public ProcessInstance load(Long processId) { return instances.get(processId); }
        public void delete(Long processId) { instances.remove(processId); }
        public List<ProcessInstance> findRunning() {
            return instances.values().stream().filter(i -> i.getStatus() == ProcessStatus.RUNNING).toList();
        }
    }
}
