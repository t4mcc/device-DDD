package org.dxy.cases.policy;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.alarm.AlarmService;
import org.dxy.cases.handler.DeviceStateCommandHandler;
import org.dxy.domain.command.disc.MarkDiscAbnormalCommand;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskTerminationPolicyTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();
    private static final DriveId DRIVE = DriveId.builder().value(20L).build();
    private static final DiscId DISC = DiscId.builder().value(10L).build();
    private static final DeviceId DEVICE = DeviceId.builder().value(1L).build();

    private final TaskRepository taskRepository = mock(TaskRepository.class);
    private final DriveRepository driveRepository = mock(DriveRepository.class);
    private final DeviceRepository deviceRepository = mock(DeviceRepository.class);
    private final AlarmService alarmService = mock(AlarmService.class);
    private final DeviceStateCommandHandler commandHandler = mock(DeviceStateCommandHandler.class);
    private final Task task = mock(Task.class);
    private final Drive drive = mock(Drive.class);
    private final Device device = mock(Device.class);
    private TaskTerminationPolicy policy;

    @BeforeEach
    void setUp() {
        when(taskRepository.getById(TASK)).thenReturn(Optional.of(task));
        when(task.getStatus()).thenReturn(TaskStatus.RUNNING);
        when(task.getDriveId()).thenReturn(DRIVE);
        when(task.pullEvents()).thenReturn(List.of());
        when(driveRepository.getById(DRIVE)).thenReturn(drive);
        when(deviceRepository.load(any())).thenReturn(device);
        policy = new TaskTerminationPolicy(taskRepository, driveRepository, deviceRepository,
                alarmService, commandHandler, new EventBus());
    }

    @Test
    void failureWithoutDiscReleasesDriveAndAlarms() {
        when(drive.getCurrentDiscId()).thenReturn(null);

        policy.onFailure(TASK, DRIVE, "E_FAIL", "boom");

        verify(task).fail("E_FAIL", "boom");
        verify(drive).forceRelease(TASK);
        verify(device).releaseLock(TASK);
        verify(alarmService).raiseAlarm(eq("TASK_FAILED"), eq(TASK), eq(DEVICE.value()), anyString());
    }

    @Test
    void failureWithDiscMarksAbnormalWithoutForceRelease() {
        when(drive.getCurrentDiscId()).thenReturn(DISC);

        policy.onFailure(TASK, DRIVE, "E_FAIL", "boom");

        verify(commandHandler).handle(any(MarkDiscAbnormalCommand.class));
        verify(drive, never()).forceRelease(any());
        verify(device).releaseLock(TASK);
    }

    @Test
    void manualRequiredDoesNotRaiseFailureAlarm() {
        when(drive.getCurrentDiscId()).thenReturn(null);

        policy.onManualRequired(TASK, DRIVE, "timeout");

        verify(task).fail("MANUAL_REQUIRED", "timeout");
        verify(alarmService, never()).raiseAlarm(any(), any(), any(), any());
    }
}
