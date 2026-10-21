package org.dxy.domain.model.aggregate;

import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.task.BurnTaskCreatedEvent;
import org.dxy.domain.event.task.MoveTaskCreatedEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TaskType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TaskTest {

    private TaskId taskId() {
        return TaskId.builder().value(1L).build();
    }

    private DriveId driveId() {
        return DriveId.builder().value(20L).build();
    }

    @Test
    void createBurnEmitsCreatedEvent() {
        Task task = Task.createBurn(taskId(), "ORDER-1", driveId());

        assertEquals(TaskType.BURN, task.getTaskType());
        assertEquals(TaskStatus.RUNNING, task.getStatus());
        assertEquals(driveId(), task.getDriveId());

        List<DomainEvent> events = task.pullEvents();
        assertEquals(1, events.size());
        assertInstanceOf(BurnTaskCreatedEvent.class, events.get(0));
        BurnTaskCreatedEvent created = (BurnTaskCreatedEvent) events.get(0);
        assertEquals("ORDER-1", created.businessSource());
    }

    @Test
    void assignDiscAndDriveSetsResources() {
        Task task = Task.createBurn(taskId(), "ORDER-1", driveId());
        task.pullEvents();

        DiscId discId = DiscId.builder().value(10L).build();
        task.assignDiscAndDrive(discId, driveId());

        assertEquals(discId, task.getDiscId());
        assertEquals(driveId(), task.getDriveId());
        assertEquals(1, task.pullEvents().size());
    }

    @Test
    void completeMarksSuccess() {
        Task task = Task.createBurn(taskId(), "ORDER-1", driveId());
        task.pullEvents();

        task.complete("SUCCESS");

        assertEquals(TaskStatus.SUCCESS, task.getStatus());
        assertInstanceOf(TaskCompletedEvent.class, task.pullEvents().get(0));
    }

    @Test
    void failMarksFailed() {
        Task task = Task.createBurn(taskId(), "ORDER-1", driveId());
        task.pullEvents();

        task.fail("BURN_FAILED", "刻录失败");

        assertEquals(TaskStatus.FAILED, task.getStatus());
        assertEquals("BURN_FAILED", task.getErrorCode());
        assertInstanceOf(TaskFailedEvent.class, task.pullEvents().get(0));
    }

    @Test
    void cancelMarksCancelled() {
        Task task = Task.createBurn(taskId(), "ORDER-1", driveId());
        task.pullEvents();

        task.cancel("操作员取消");

        assertEquals(TaskStatus.CANCELLED, task.getStatus());
        assertInstanceOf(TaskCancelledEvent.class, task.pullEvents().get(0));
    }

    @Test
    void cannotCancelCompletedTask() {
        Task task = Task.createBurn(taskId(), "ORDER-1", driveId());
        task.complete("SUCCESS");

        assertThrows(IllegalStateException.class, () -> task.cancel("too late"));
    }

    @Test
    void createMoveStoresDiscAndDrive() {
        Task task = Task.createMove(taskId(), "ORDER-1", discId(), driveId());

        assertEquals(TaskType.MOVE, task.getTaskType());
        assertEquals(discId(), task.getDiscId());
        assertEquals(driveId(), task.getDriveId());
        assertNull(task.getTargetLocation());

        MoveTaskCreatedEvent event = (MoveTaskCreatedEvent) task.pullEvents().get(0);
        assertEquals(discId(), event.discId());
        assertEquals(driveId(), event.targetDriveId());
    }

    @Test
    void createMoveRejectsMissingDiscOrDrive() {
        assertThrows(IllegalArgumentException.class,
                () -> Task.createMove(taskId(), "ORDER-1", null, driveId()));
        assertThrows(IllegalArgumentException.class,
                () -> Task.createMove(taskId(), "ORDER-1", discId(), null));
    }

    private DiscId discId() {
        return DiscId.builder().value(10L).build();
    }
}
