package org.dxy.domain.model.aggregate;

import org.dxy.domain.command.burn.TaskCreatedCommand;
import org.dxy.domain.command.task.CompleteDeviceConfigCommand;
import org.dxy.domain.command.task.FailDeviceConfigCommand;
import org.dxy.domain.command.task.TaskCancelledCommand;
import org.dxy.domain.command.task.TaskCompletedCommand;
import org.dxy.domain.command.task.TaskFailedCommand;
import org.dxy.domain.command.task.TaskPausedCommand;
import org.dxy.domain.command.task.TaskResumedCommand;
import org.dxy.domain.command.task.TaskStartedCommand;
import org.dxy.domain.event.burn.TaskCreatedEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.event.task.TaskPausedEvent;
import org.dxy.domain.event.task.TaskResumedEvent;
import org.dxy.domain.event.task.TaskStartedEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TaskType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskTest {

    @Test
    void completeDeviceConfigTask() {
        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(TaskId.of(1L))
                .taskType(TaskType.DEVICE_CONFIG)
                .build());

        task.handle(CompleteDeviceConfigCommand.builder()
                .taskId(task.getTaskId())
                .deviceId(DeviceId.of(100L))
                .build());

        assertEquals(DeviceId.of(100L), task.getDeviceId());
        assertEquals(TaskStatus.SUCCESS, task.getStatus());
        assertInstanceOf(TaskCreatedEvent.class, task.pullEvents().get(0));
    }

    @Test
    void deviceConfigCannotCompleteNonDeviceConfigTask() {
        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(TaskId.of(1L))
                .taskType(TaskType.BURN)
                .build());

        assertThrows(IllegalStateException.class, () ->
                task.handle(CompleteDeviceConfigCommand.builder()
                        .taskId(task.getTaskId())
                        .deviceId(DeviceId.of(100L))
                        .build()));
    }

    @Test
    void failDeviceConfigTask() {
        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(TaskId.of(1L))
                .taskType(TaskType.DEVICE_CONFIG)
                .build());

        task.handle(FailDeviceConfigCommand.builder()
                .taskId(task.getTaskId())
                .errorCode("ERR")
                .errorReason("failed")
                .build());

        assertEquals(TaskStatus.FAILED, task.getStatus());
        assertEquals("ERR", task.getErrorCode());
        assertEquals("failed", task.getErrorReason());
    }

    @Test
    void taskLifecycle() {
        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(TaskId.of(1L))
                .taskType(TaskType.BURN)
                .build());
        assertEquals(TaskStatus.NEW, task.getStatus());

        task.handle(TaskStartedCommand.builder().taskId(task.getTaskId()).taskType(TaskType.BURN).build());
        assertEquals(TaskStatus.RUNNING, task.getStatus());
        assertInstanceOf(TaskStartedEvent.class, task.pullEvents().get(0));

        task.handle(TaskCompletedCommand.builder().taskId(task.getTaskId()).taskType(TaskType.BURN).build());
        assertEquals(TaskStatus.SUCCESS, task.getStatus());
        assertInstanceOf(TaskCompletedEvent.class, task.pullEvents().get(0));
    }

    @Test
    void taskFailure() {
        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(TaskId.of(1L))
                .taskType(TaskType.BURN)
                .build());

        task.handle(TaskFailedCommand.builder()
                .taskId(task.getTaskId()).taskType(TaskType.BURN)
                .errorCode("ERR").errorReason("failed").build());

        assertEquals(TaskStatus.FAILED, task.getStatus());
        assertEquals("ERR", task.getErrorCode());
        assertEquals("failed", task.getErrorReason());
        assertInstanceOf(TaskFailedEvent.class, task.pullEvents().get(0));
    }

    @Test
    void taskPauseResumeCancel() {
        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(TaskId.of(1L))
                .taskType(TaskType.BURN)
                .build());
        task.handle(TaskStartedCommand.builder().taskId(task.getTaskId()).taskType(TaskType.BURN).build());
        assertEquals(TaskStatus.RUNNING, task.getStatus());

        task.handle(new TaskPausedCommand(task.getTaskId(), "pause reason"));
        assertEquals(TaskStatus.PAUSED, task.getStatus());
        assertInstanceOf(TaskPausedEvent.class, task.pullEvents().get(0));

        task.handle(new TaskResumedCommand(task.getTaskId()));
        assertEquals(TaskStatus.RUNNING, task.getStatus());
        assertInstanceOf(TaskResumedEvent.class, task.pullEvents().get(0));

        task.handle(new TaskCancelledCommand(task.getTaskId(), "cancel reason"));
        assertEquals(TaskStatus.CANCELLED, task.getStatus());
        assertEquals("cancel reason", task.getErrorReason());
        assertInstanceOf(TaskCancelledEvent.class, task.pullEvents().get(0));
    }
}
