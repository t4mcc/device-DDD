package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import org.dxy.domain.command.task.CreateBurnTaskCommand;
import org.dxy.domain.command.task.CreateMoveTaskCommand;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.dto.device.TaskResult;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 下发入口校验：设备未激活时拦截并提示，激活后才允许创建任务。
 * <p>激活状态是 Device 聚合不变式；拦截属于应用/调度入口职责。</p>
 */
class CreateTaskUseCaseImplTest {

    private static final DeviceId DEV = DeviceId.builder().value(1L).build();
    private static final DriveId DRIVE = DriveId.builder().value(20L).build();
    private static final DiscId DISC = DiscId.builder().value(10L).build();
    private static final TaskId TASK = TaskId.builder().value(100L).build();

    @Test
    void rejectsDispatchWhenDeviceNotActivated() {
        Fixture f = new Fixture(false);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> f.useCase.createBurn(CreateBurnTaskCommand.builder()
                        .taskId(TASK).businessSource("ORDER-1").targetDriveId(DRIVE).build()));

        assertEquals("设备未激活，不能下发任务", ex.getMessage());
        assertTrue(f.tasks.isEmpty(), "未激活时不得落库任务");
    }

    @Test
    void allowsDispatchWhenDeviceActivated() {
        Fixture f = new Fixture(true);

        TaskResult result = f.useCase.createBurn(CreateBurnTaskCommand.builder()
                .taskId(TASK).businessSource("ORDER-1").targetDriveId(DRIVE).build());

        assertEquals(TASK.value(), result.taskId());
        assertTrue(f.tasks.containsKey(TASK.value()), "激活后任务应落库");
    }

    @Test
    void moveTaskStoresDiscAndDrive() {
        Fixture f = new Fixture(true);

        f.useCase.createMove(CreateMoveTaskCommand.builder()
                .discId(DISC).targetDriveId(DRIVE).build());

        Task task = f.tasks.get(999L);
        assertNotNull(task, "装盘任务应落库");
        assertEquals(DISC, task.getDiscId(), "任务应记录光盘");
        assertEquals(DRIVE, task.getDriveId(), "任务应记录目标光驱");
        assertNull(task.getTargetLocation(), "装盘任务不应有目标槽位");
    }

    @Test
    void moveTaskRejectsMissingDiscOrDrive() {
        Fixture f = new Fixture(true);

        assertThrows(IllegalArgumentException.class, () -> f.useCase.createMove(
                CreateMoveTaskCommand.builder().discId(null).targetDriveId(DRIVE).build()));
        assertThrows(IllegalArgumentException.class, () -> f.useCase.createMove(
                CreateMoveTaskCommand.builder().discId(DISC).targetDriveId(null).build()));
        assertTrue(f.tasks.isEmpty(), "非法请求不应落库");
    }

    private static class Fixture {
        final Map<Long, Task> tasks = new HashMap<>();
        final Device device;
        final CreateTaskUseCaseImpl useCase;

        Fixture(boolean activated) {
            device = Device.register(DEV, "127.0.0.1", 9000, DeviceModel.CDL_600);
            if (activated) {
                device.activate();
            }
            device.pullEvents();

            TaskRepository taskRepository = new TaskRepository() {
                public Optional<Task> getById(TaskId id) { return Optional.ofNullable(tasks.get(id.value())); }
                public void save(Task t) { tasks.put(t.getTaskId().value(), t); }
                public void update(Task t) { tasks.put(t.getTaskId().value(), t); }
            };
            DeviceRepository deviceRepository = new DeviceRepository() {
                public Device load(DeviceId id) { return id != null && id.value() == 1L ? device : null; }
                public void save(Device d) { }
            };
            useCase = new CreateTaskUseCaseImpl(taskRepository, deviceRepository, () -> 999L, new EventBus());
        }
    }
}
