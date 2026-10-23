package org.dxy.cases.process.move;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.service.DiscMoveContext;
import org.dxy.domain.service.DiscMoveResult;
import org.dxy.domain.service.DiscMoveService;
import org.dxy.domain.service.MoveStep;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MoveTaskHandlerTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();
    private static final DeviceId DEVICE = DeviceId.builder().value(1L).build();
    private static final DiscId DISC = DiscId.builder().value(10L).build();
    private static final DriveId DRIVE = DriveId.builder().value(20L).build();
    private static final MagazineId MAGAZINE = MagazineId.builder().value(30L).build();

    private final TaskRepository taskRepository = mock(TaskRepository.class);
    private final DiscRepository discRepository = mock(DiscRepository.class);
    private final DeviceRepository deviceRepository = mock(DeviceRepository.class);
    private final MagazineRepository magazineRepository = mock(MagazineRepository.class);
    private final DriveRepository driveRepository = mock(DriveRepository.class);
    private final DiscMoveService discMoveService = mock(DiscMoveService.class);
    private final TaskTerminationPolicy terminationPolicy = mock(TaskTerminationPolicy.class);
    private final Task task = mock(Task.class);
    private final Disc disc = mock(Disc.class);
    private final Device device = mock(Device.class);
    private final Magazine magazine = mock(Magazine.class);
    private final Drive drive = mock(Drive.class);
    private final MoveTaskHandler handler = new MoveTaskHandler(taskRepository, discRepository,
            deviceRepository, magazineRepository, driveRepository, discMoveService,
            terminationPolicy, new EventBus());

    MoveTaskHandlerTest() {
        when(taskRepository.getById(TASK)).thenReturn(Optional.of(task));
        when(task.getDiscId()).thenReturn(DISC);
        when(task.getDriveId()).thenReturn(DRIVE);
        when(task.getDeviceId()).thenReturn(DEVICE);
        when(task.pullEvents()).thenReturn(List.of());
        when(discRepository.getById(DISC)).thenReturn(disc);
        when(disc.getDiscId()).thenReturn(DISC);
        when(disc.getCurrentLocation()).thenReturn(new DiscLocation.InMagazineSlot(MAGAZINE, 1));
        when(deviceRepository.load(DEVICE)).thenReturn(device);
        when(device.getDeviceId()).thenReturn(DEVICE);
        when(device.isLockedBy(TASK)).thenReturn(true);
        when(device.pullEvents()).thenReturn(List.of());
        when(magazineRepository.getById(MAGAZINE)).thenReturn(magazine);
        when(magazine.pullEvents()).thenReturn(List.of());
        when(driveRepository.getById(DRIVE)).thenReturn(drive);
        when(drive.pullEvents()).thenReturn(List.of());
        when(disc.pullEvents()).thenReturn(List.of());
    }

    @Test
    void successCompletesTaskAndReleasesLock() {
        when(discMoveService.move(any(DiscMoveContext.class))).thenReturn(
                new DiscMoveResult(true, List.of(), null, List.of(), null, null));

        handler.handle(TASK);

        verify(discMoveService).move(any(DiscMoveContext.SlotToDrive.class));
        verify(task).complete("SUCCESS");
        verify(taskRepository).update(task);
        verify(device).releaseLock(TASK);
        verify(terminationPolicy, never()).onFailure(any(), any(), any(), any());
    }

    @Test
    void failureDelegatesToTerminationPolicy() {
        when(discMoveService.move(any(DiscMoveContext.class))).thenReturn(
                new DiscMoveResult(false, List.of(), MoveStep.PICK_DISC, List.of(), "E_PICK", "卡盘"));

        handler.handle(TASK);

        verify(terminationPolicy).onFailure(eq(TASK), eq(DRIVE), eq("E_PICK"), eq("卡盘"));
    }
}
