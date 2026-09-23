package org.dxy.domain.model.policy;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.compensation.AlarmService;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

/**
 * 失败/取消/完成 扫尾：FailTask + ForceReleaseDrive + ReleaseDeviceLock（执行权释放唯一入口）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CompensationPolicy {

    private static final DeviceId DEMO_DEVICE = DeviceId.builder().value(1L).build();

    private final TaskRepository taskRepository;
    private final DriveRepository driveRepository;
    private final DeviceRepository deviceRepository;
    private final AlarmService alarmService;
    private final EventBus eventBus;

    public void onFailure(TaskId taskId, DriveId driveId, String errorCode, String reason) {
        taskRepository.getById(taskId).ifPresent(task -> {
            task.fail(errorCode, reason);
            taskRepository.update(task);
            flush(task);
        });
        if (driveId != null) {
            Drive drive = driveRepository.getById(driveId);
            if (drive != null) {
                drive.forceRelease(taskId);
                driveRepository.save(drive);
                flush(drive);
            }
        }
        releaseLock(taskId);
        alarmService.raiseAlarm("TASK_FAILED", taskId, DEMO_DEVICE.value(), errorCode + ": " + reason);
    }

    public void onTaskCompleted(TaskId taskId) {
        releaseLock(taskId);
    }

    public void onCancelled(TaskId taskId) {
        releaseLock(taskId);
    }

    private void releaseLock(TaskId taskId) {
        Device device = deviceRepository.load(DEMO_DEVICE);
        if (device != null) {
            device.releaseLock(taskId);
            deviceRepository.save(device);
        }
    }

    private void flush(org.dxy.domain.model.aggregate.Aggregate aggregate) {
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }
}
