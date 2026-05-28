package org.dxy.domain.model.aggregate;

import org.dxy.domain.command.burn.TaskCreatedCommand;
import org.dxy.domain.event.burn.TaskCreatedEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TaskStep;
import org.dxy.type.constant.TaskType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TaskTest {

    @Test
    void completeDeviceConfigTask() {
        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(TaskId.of(1L))
                .taskType(TaskType.DEVICE_CONFIG)
                .build());

        task.completeDeviceConfig(DeviceId.of(100L));

        assertEquals(DeviceId.of(100L), task.getDeviceId());
        assertEquals(TaskStep.DEVICE_CONFIG, task.getStep());
        assertEquals(TaskStatus.COMPLETED, task.getStatus());
        assertInstanceOf(TaskCreatedEvent.class, task.pullEvents().get(0));
    }

    @Test
    void deviceConfigCannotCompleteNonDeviceConfigTask() {
        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(TaskId.of(1L))
                .taskType(TaskType.BURN)
                .build());

        assertThrows(IllegalStateException.class, () -> task.completeDeviceConfig(DeviceId.of(100L)));
    }

    @Test
    void failDeviceConfigTask() {
        Task task = Task.create(TaskCreatedCommand.builder()
                .taskId(TaskId.of(1L))
                .taskType(TaskType.DEVICE_CONFIG)
                .build());

        task.failDeviceConfig("ERR", "failed");

        assertEquals(TaskStep.DEVICE_CONFIG, task.getStep());
        assertEquals(TaskStatus.FAILED, task.getStatus());
        assertEquals("ERR", task.getErrorCode());
        assertEquals("failed", task.getErrorReason());
    }
}
