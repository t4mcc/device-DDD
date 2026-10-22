package org.dxy.cases.process;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.domain.model.vo.id.TaskId;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * PM 生命周期：边界取消、在途取消等待、有界重试。
 */
class ProcessManagerLifecycleTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();

    @Test
    void cancelsAtStateBoundary() {
        Fixture f = new Fixture(0, false, 0);
        ProcessInstance instance = f.instance();
        f.store.save(instance);
        instance.setInFlightAction(null);

        f.manager.cancel(instance, "operator");

        assertEquals(ProcessStatus.CANCELLED, f.store.get(TASK.value()).getStatus());
        verify(f.policy).compensate(eq(instance), eq(ProcessTermination.CANCELLATION));
    }

    @Test
    void cancelDuringActionWaitsForCompletion() {
        Fixture f = new Fixture(0, false, 0);
        ProcessInstance instance = f.instance();
        f.store.save(instance);
        instance.setInFlightAction("DO_WORK");

        f.manager.cancel(instance, "operator");

        assertTrue(instance.isCancelRequested());
        assertEquals(ProcessStatus.RUNNING, instance.getStatus());
        verify(f.policy, never()).compensate(any(), any());

        f.manager.complete(TASK);

        assertEquals(ProcessStatus.CANCELLED, f.store.get(TASK.value()).getStatus());
        verify(f.policy).compensate(eq(instance), eq(ProcessTermination.CANCELLATION));
    }

    @Test
    void retryableActionRetriesThenFails() {
        Fixture f = new Fixture(2, true, 1);
        ProcessInstance instance = f.instance();
        f.store.save(instance);

        f.manager.run(instance);

        assertEquals(ProcessStatus.FAILED, f.store.get(TASK.value()).getStatus());
        assertEquals(1, f.store.get(TASK.value()).getRetryCount());
        verify(f.policy).compensate(eq(instance), eq(ProcessTermination.FAILURE));
    }

    @Test
    void nonRetryableActionFailsImmediately() {
        Fixture f = new Fixture(1, false, 3);
        ProcessInstance instance = f.instance();
        f.store.save(instance);

        f.manager.run(instance);

        assertEquals(ProcessStatus.FAILED, f.store.get(TASK.value()).getStatus());
        assertEquals(0, f.store.get(TASK.value()).getRetryCount());
        verify(f.policy).compensate(eq(instance), eq(ProcessTermination.FAILURE));
    }

    private static class TestDefinition implements ProcessDefinition {
        private int failures;
        private final boolean retryable;
        private final int maxRetries;

        TestDefinition(int failures, boolean retryable, int maxRetries) {
            this.failures = failures;
            this.retryable = retryable;
            this.maxRetries = maxRetries;
        }

        public String key() { return "TEST"; }
        public String initialState() { return "WORK"; }
        public String nextState(String currentState, String eventType) {
            return "WORK".equals(currentState) && "Done".equals(eventType) ? "DONE" : null;
        }
        public String actionFor(String currentState, ProcessContext context) {
            return "WORK".equals(currentState) ? "DO_WORK" : null;
        }
        public boolean isTerminal(String currentState) { return "DONE".equals(currentState); }
        public boolean isCompletionAction(String action) { return false; }
        public boolean isCompensable(String action) { return false; }
        public boolean isRetryable(String action) { return retryable; }
        public int maxRetries() { return maxRetries; }
        public void execute(String action, ProcessContext context) {
            if (failures > 0) {
                failures--;
                throw new IllegalStateException("boom");
            }
        }
    }

    private static class TestProcessManager extends ProcessManager {
        private final TestDefinition definition;

        TestProcessManager(ProcessStateStore store, CompensationPolicy policy, EventBus bus, TestDefinition definition) {
            super(store, policy, bus);
            this.definition = definition;
        }

        @Override
        protected ProcessDefinition definitionFor(ProcessInstance instance) {
            return definition;
        }

        @Override
        protected void onProcessCompleted(ProcessInstance instance) {
        }

        void run(ProcessInstance instance) {
            runNext(instance);
        }

        void complete(TaskId taskId) {
            onCompleted(taskId, "Done");
        }
    }

    private static class Fixture {
        final CompensationPolicy policy = mock(CompensationPolicy.class);
        final ProcessStateStore store = new ProcessStateStore(new InMemoryProcessRepository());
        final TestProcessManager manager;

        Fixture(int failures, boolean retryable, int maxRetries) {
            when(policy.compensate(any(), any())).thenReturn(CompensationResult.ok());
            manager = new TestProcessManager(store, policy, new EventBus(),
                    new TestDefinition(failures, retryable, maxRetries));
        }

        ProcessInstance instance() {
            Map<String, Object> context = new HashMap<>();
            context.put("deviceId", 1L);
            return ProcessInstance.builder()
                    .processId(TASK.value())
                    .definitionKey("TEST")
                    .currentState("WORK")
                    .status(ProcessStatus.RUNNING)
                    .context(context)
                    .maxRetries(3)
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
