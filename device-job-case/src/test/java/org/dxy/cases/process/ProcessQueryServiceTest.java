package org.dxy.cases.process;

import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.vo.ProcessInstanceView;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 只读查询：按任务/设备返回流程实例视图。
 */
class ProcessQueryServiceTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();

    @Test
    void queriesByTaskAndDevice() {
        ProcessStateStore store = new ProcessStateStore(new InMemoryProcessRepository());
        Map<String, Object> context = new HashMap<>();
        context.put("deviceId", 1L);
        ProcessInstance instance = ProcessInstance.builder()
                .processId(TASK.value())
                .definitionKey("MOVE")
                .currentState("CARRY_TO_TARGET")
                .inFlightAction("CARRY_TO_TARGET")
                .status(ProcessStatus.RUNNING)
                .context(context)
                .compensationLog(List.of(CompensationEntry.builder()
                        .action("PICK_DISC").completedAt(LocalDateTime.now()).build()))
                .lastProgressAt(LocalDateTime.now())
                .build();
        store.save(instance);
        ProcessQueryService service = new ProcessQueryService(store);

        ProcessInstanceView view = service.byTaskId(TASK.value());
        assertNotNull(view);
        assertEquals("MOVE", view.definitionKey());
        assertEquals("CARRY_TO_TARGET", view.inFlightAction());
        assertEquals("RUNNING", view.status());
        assertEquals(1, view.compensationLog().size());
        assertEquals("PICK_DISC", view.compensationLog().get(0).action());

        assertEquals(1, service.runningByDevice(1L).size());
        assertEquals(0, service.runningByDevice(2L).size());
        assertNull(service.byTaskId(999L));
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
