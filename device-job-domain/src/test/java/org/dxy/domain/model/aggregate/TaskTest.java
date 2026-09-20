package org.dxy.domain.model.aggregate;

import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskState;
import org.dxy.type.constant.TaskStep;
import org.dxy.type.constant.TaskType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TaskTest {

    @Test
    void testCreateTask() {
        TaskId taskId = TaskId.builder().value(1L).build();
        Task task = Task.create(taskId, TaskType.BURN, Location.slot(1L), Location.slot(2L));

        assertNotNull(task);
        assertEquals(taskId, task.getTaskId());
        assertEquals(TaskType.BURN, task.getTaskType());
        assertEquals(TaskState.CREATED, task.getState());
        assertEquals(TaskStep.INIT, task.getCurrentStep());
        assertEquals(0, task.getRetryCount());
        assertEquals(3, task.getMaxRetries());
    }

    @Test
    void testAllocateResources() {
        TaskId taskId = TaskId.builder().value(1L).build();
        Task task = Task.create(taskId, TaskType.BURN, Location.slot(1L), Location.slot(2L));

        task.allocateResources(
                org.dxy.domain.model.vo.id.DiscId.builder().value(10L).build(),
                org.dxy.domain.model.vo.id.DriveId.builder().value(20L).build()
        );

        assertEquals(TaskState.PENDING, task.getState());
        assertEquals(TaskStep.ALLOCATING, task.getCurrentStep());
        assertNotNull(task.getDiscId());
        assertNotNull(task.getDriveId());
    }

    @Test
    void testStartExecution() {
        TaskId taskId = TaskId.builder().value(1L).build();
        Task task = Task.create(taskId, TaskType.BURN, Location.slot(1L), Location.slot(2L));
        task.allocateResources(
                org.dxy.domain.model.vo.id.DiscId.builder().value(10L).build(),
                org.dxy.domain.model.vo.id.DriveId.builder().value(20L).build()
        );

        task.startExecution();

        assertEquals(TaskState.EXECUTING, task.getState());
        assertEquals(TaskStep.MOVING, task.getCurrentStep());
    }

    @Test
    void testComplete() {
        TaskId taskId = TaskId.builder().value(1L).build();
        Task task = Task.create(taskId, TaskType.BURN, Location.slot(1L), Location.slot(2L));
        task.allocateResources(
                org.dxy.domain.model.vo.id.DiscId.builder().value(10L).build(),
                org.dxy.domain.model.vo.id.DriveId.builder().value(20L).build()
        );
        task.startExecution();

        task.complete();

        assertEquals(TaskState.COMPLETED, task.getState());
        assertEquals(TaskStep.COMPLETED, task.getCurrentStep());
    }

    @Test
    void testFail() {
        TaskId taskId = TaskId.builder().value(1L).build();
        Task task = Task.create(taskId, TaskType.BURN, Location.slot(1L), Location.slot(2L));

        task.fail("ERROR_001", "测试错误");

        assertEquals(TaskState.FAILED, task.getState());
        assertEquals("ERROR_001", task.getErrorCode());
        assertEquals("测试错误", task.getErrorReason());
    }

    @Test
    void testCanRetry() {
        TaskId taskId = TaskId.builder().value(1L).build();
        Task task = Task.create(taskId, TaskType.BURN, Location.slot(1L), Location.slot(2L));

        // 未失败时不能重试
        assertFalse(task.canRetry());

        // 失败后可以重试
        task.fail("ERROR_001", "测试错误");
        assertTrue(task.canRetry());

        // 超过最大重试次数后不能重试
        task.retry();
        task.retry();
        task.retry();
        assertFalse(task.canRetry());
    }

    @Test
    void testCancel() {
        TaskId taskId = TaskId.builder().value(1L).build();
        Task task = Task.create(taskId, TaskType.BURN, Location.slot(1L), Location.slot(2L));

        task.cancel();

        assertEquals(TaskState.CANCELLED, task.getState());
    }
}