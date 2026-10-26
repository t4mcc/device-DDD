package org.dxy.cases.dispatch;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.execution.TaskExecutor;
import org.dxy.cases.execution.TaskExecutorRegistry;
import org.dxy.cases.process.ProcessInstance;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.cases.process.ProcessStatus;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.TaskFactory;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TaskType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskSchedulerTest {

    private static final DeviceId DEVICE = DeviceId.builder().value(1L).build();

    private TaskRepository taskRepository;
    private DeviceRepository deviceRepository;
    private TaskExecutorRegistry executorRegistry;
    private ProcessStateStore processStateStore;
    private TaskExecutor executor;
    private TaskScheduler scheduler;

    @BeforeEach
    void setUp() {
        taskRepository = mock(TaskRepository.class);
        deviceRepository = mock(DeviceRepository.class);
        executorRegistry = mock(TaskExecutorRegistry.class);
        processStateStore = mock(ProcessStateStore.class);
        executor = mock(TaskExecutor.class);
        scheduler = new TaskScheduler(taskRepository, deviceRepository, executorRegistry,
                processStateStore, new EventBus());
        when(executorRegistry.get(TaskType.ROTATE_DRUM)).thenReturn(executor);
        when(deviceRepository.load(any())).thenReturn(null);
    }

    @Test
    void sweepFailsOrphanRunningTaskAndDispatchesPendingTask() {
        Task stale = runningTask(1L);
        Task pending = pendingTask(2L);
        stubTasks(pending);
        when(taskRepository.findRunning()).thenReturn(List.of(stale));
        when(taskRepository.getById(any())).thenAnswer(inv -> byId(inv.getArgument(0), stale, pending));

        scheduler.sweep();

        assertEquals(TaskStatus.FAILED, stale.getStatus());
        assertEquals("TASK_INTERRUPTED", stale.getErrorCode());
        assertEquals(TaskStatus.SUCCESS, pending.getStatus());
        verify(executor).execute(pending);
    }

    @Test
    void sweepWaitsWhenRunningTaskHasActiveProcessInstance() {
        Task running = runningTask(1L);
        Task pending = pendingTask(2L);
        stubTasks(pending);
        when(taskRepository.findRunning()).thenReturn(List.of(running));
        when(processStateStore.get(1L)).thenReturn(
                ProcessInstance.builder().processId(1L).status(ProcessStatus.RUNNING).build());

        scheduler.sweep();

        assertEquals(TaskStatus.RUNNING, running.getStatus());
        assertEquals(TaskStatus.PENDING, pending.getStatus());
        verify(executor, never()).execute(any());
    }

    @Test
    void sweepDispatchesPendingTaskWhenDeviceIsIdle() {
        Task pending = pendingTask(2L);
        stubTasks(pending);
        when(taskRepository.findRunning()).thenReturn(List.of());
        when(taskRepository.getById(any())).thenAnswer(inv -> byId(inv.getArgument(0), null, pending));

        scheduler.sweep();

        assertEquals(TaskStatus.SUCCESS, pending.getStatus());
        verify(executor).execute(pending);
    }

    private void stubTasks(Task pending) {
        when(taskRepository.findPending()).thenReturn(List.of(pending));
        when(taskRepository.findNextPending(DEVICE))
                .thenReturn(Optional.of(pending), Optional.empty());
        doAnswer(inv -> {
            Task task = inv.getArgument(0);
            task.complete("SUCCESS");
            return null;
        }).when(executor).execute(any(Task.class));
    }

    private Optional<Task> byId(TaskId taskId, Task running, Task pending) {
        if (running != null && running.getTaskId().value().equals(taskId.value())) {
            return Optional.of(running);
        }
        if (pending != null && pending.getTaskId().value().equals(taskId.value())) {
            return Optional.of(pending);
        }
        return Optional.empty();
    }

    private Task runningTask(Long id) {
        Task task = TaskFactory.createRotateDrum(TaskId.builder().value(id).build(), DEVICE, 1);
        task.start();
        return task;
    }

    private Task pendingTask(Long id) {
        return TaskFactory.createRotateDrum(TaskId.builder().value(id).build(), DEVICE, 2);
    }
}
