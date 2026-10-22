package org.dxy.cases.process;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.domain.model.vo.id.TaskId;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * ProcessManager 的恢复协议：状态边界继续、动作在途转人工。
 */
class ProcessManagerResumeTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();

    @Test
    void resumeAtStateBoundaryCompletes() {
        Fixture f = new Fixture();
        ProcessInstance instance = f.instance(null);
        f.store.save(instance);

        f.manager.resume(instance);

        assertTrue(f.manager.completed, "状态边界应继续并完成");
        assertNull(f.store.get(TASK.value()), "完成后实例应删除");
    }

    @Test
    void resumeWithInFlightActionGoesManual() {
        Fixture f = new Fixture();
        ProcessInstance instance = f.instance("IN_FLIGHT");
        f.store.save(instance);

        f.manager.resume(instance);

        assertEquals(ProcessStatus.MANUAL_REQUIRED, f.store.get(TASK.value()).getStatus());
        verify(f.compensationPolicy).onFailure(eq(TASK), any(), eq("MANUAL_REQUIRED"), any());
    }

    private static class TestDefinition implements ProcessDefinition {
        public String key() { return "TEST"; }
        public String initialState() { return "START"; }
        public String nextState(String currentState, String eventType) { return null; }
        public String actionFor(String currentState, ProcessContext context) {
            return "START".equals(currentState) ? "COMPLETE" : null;
        }
        public boolean isTerminal(String currentState) { return "COMPLETED".equals(currentState); }
        public boolean isCompletionAction(String action) { return "COMPLETE".equals(action); }
        public boolean isCompensable(String action) { return false; }
        public void execute(String action, ProcessContext context) { }
    }

    private static class TestProcessManager extends ProcessManager {
        private final ProcessDefinition definition = new TestDefinition();
        private boolean completed;

        TestProcessManager(ProcessStateStore store, CompensationPolicy policy, EventBus bus) {
            super(store, policy, bus);
        }

        @Override
        protected ProcessDefinition definitionFor(ProcessInstance instance) {
            return definition;
        }

        @Override
        protected void onProcessCompleted(ProcessInstance instance) {
            completed = true;
        }
    }

    private static class Fixture {
        final CompensationPolicy compensationPolicy = mock(CompensationPolicy.class);
        final ProcessStateStore store = new ProcessStateStore(new InMemoryProcessRepository());
        final TestProcessManager manager =
                new TestProcessManager(store, compensationPolicy, new EventBus());

        ProcessInstance instance(String inFlightAction) {
            Map<String, Object> context = new HashMap<>();
            context.put("deviceId", 1L);
            return ProcessInstance.builder()
                    .processId(TASK.value())
                    .definitionKey("TEST")
                    .currentState("START")
                    .inFlightAction(inFlightAction)
                    .status(ProcessStatus.RUNNING)
                    .context(context)
                    .build();
        }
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
