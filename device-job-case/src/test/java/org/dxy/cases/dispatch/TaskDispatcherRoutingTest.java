package org.dxy.cases.dispatch;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.process.ProcessStartContext;
import org.dxy.cases.process.burn.BurnProcessManager;
import org.dxy.cases.process.migrate.MigrateProcessManager;
import org.dxy.cases.process.move.MoveProcessManager;
import org.dxy.cases.process.scan.ScanProcessManager;
import org.dxy.domain.event.task.BurnTaskCreatedEvent;
import org.dxy.domain.event.task.MigrateTaskCreatedEvent;
import org.dxy.domain.event.task.MoveTaskCreatedEvent;
import org.dxy.domain.event.task.ScanTaskCreatedEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 任务派发：按 TaskType 选择独立 PM。 */
class TaskDispatcherRoutingTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();
    private static final DiscId DISC = DiscId.builder().value(10L).build();
    private static final DriveId DRIVE = DriveId.builder().value(20L).build();
    private static final DeviceId DEVICE = DeviceId.builder().value(1L).build();

    private final TaskRepository taskRepository = mock(TaskRepository.class);
    private final DiscRepository discRepository = mock(DiscRepository.class);
    private final MagazineRepository magazineRepository = mock(MagazineRepository.class);
    private final MoveProcessManager moveManager = mock(MoveProcessManager.class);
    private final BurnProcessManager burnManager = mock(BurnProcessManager.class);
    private final ScanProcessManager scanManager = mock(ScanProcessManager.class);
    private final MigrateProcessManager migrateManager = mock(MigrateProcessManager.class);
    private final TaskDispatcher dispatcher = new TaskDispatcher(taskRepository, discRepository,
            magazineRepository, moveManager, burnManager, scanManager, migrateManager, new EventBus());

    @Test
    void routesBurnToBurnManager() {
        given(Task.createBurn(TASK, "ORDER", DRIVE));
        dispatcher.on(BurnTaskCreatedEvent.builder().taskId(TASK).targetDriveId(DRIVE).build());
        verify(burnManager).start(any(ProcessStartContext.class));
    }

    @Test
    void routesScanToScanManager() {
        given(Task.createScan(TASK, "ORDER", DRIVE));
        dispatcher.on(ScanTaskCreatedEvent.builder().taskId(TASK).targetDriveId(DRIVE).build());
        verify(scanManager).start(any(ProcessStartContext.class));
    }

    @Test
    void routesMigrateToMigrateManager() {
        given(Task.createMigrate(TASK, "ORDER", DRIVE));
        dispatcher.on(MigrateTaskCreatedEvent.builder().taskId(TASK).targetDriveId(DRIVE).build());
        verify(migrateManager).start(any(ProcessStartContext.class));
    }

    @Test
    void routesMoveToMoveManager() {
        given(Task.createMove(TASK, "ORDER", DISC, DRIVE));
        dispatcher.on(MoveTaskCreatedEvent.builder().taskId(TASK).targetDriveId(DRIVE).build());
        verify(moveManager).start(any(ProcessStartContext.class));
    }

    private void given(Task task) {
        task.assignDiscAndDrive(DISC, DRIVE);
        task.assignExecutor(DEVICE);
        when(taskRepository.getById(TASK)).thenReturn(Optional.of(task));
        when(discRepository.getById(DISC)).thenReturn(Disc.create(DISC, "DISC-10", new DiscLocation.Unknown()));
    }
}
