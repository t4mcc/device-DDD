package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.device.DeviceLockRejectedEvent;
import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.domain.event.device.DeviceStatusChangedEvent;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.model.vo.DeviceLayout;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.DeviceStatus;
import org.dxy.type.constant.DrumStatus;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Device extends Aggregate {

    private DeviceId deviceId;
    private String ip;
    private Integer port;
    private DeviceStatus status;
    private DrumStatus drumStatus;
    private TaskId lockOwnerTaskId;
    private DeviceLayout layout;
    private Map<Integer, Integer> axisMap;

    public static Device register(DeviceId deviceId, String ip, Integer port) {
        Device device = Device.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .status(DeviceStatus.ONLINE)
                .drumStatus(DrumStatus.LOCKED)
                .layout(DeviceLayout.standard())
                .axisMap(new HashMap<>())
                .build();
        device.addEvent(DeviceRegisteredEvent.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .build());
        return device;
    }

    public static Device load(DeviceId deviceId, String ip, Integer port, DeviceStatus status,
                              DrumStatus drumStatus, TaskId lockOwnerTaskId, DeviceLayout layout) {
        return Device.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .status(status)
                .drumStatus(drumStatus)
                .lockOwnerTaskId(lockOwnerTaskId)
                .layout(layout != null ? layout : DeviceLayout.standard())
                .axisMap(new HashMap<>())
                .build();
    }

    public void changeStatus(DeviceStatus newStatus) {
        DeviceStatus oldStatus = this.status;
        this.status = newStatus;
        addEvent(DeviceStatusChangedEvent.builder()
                .deviceId(deviceId)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .build());
    }

    public void rotateDrum(TaskId taskId, Integer column) {
        this.drumStatus = DrumStatus.ROTATING;
        addEvent(DrumRotatedEvent.builder()
                .taskId(taskId)
                .deviceId(deviceId)
                .column(column)
                .rotatedTime(LocalDateTime.now())
                .build());
    }

    public void lockDrum() {
        this.drumStatus = DrumStatus.LOCKED;
    }

    public void acquireLock(TaskId taskId) {
        if (lockOwnerTaskId == null || lockOwnerTaskId.equals(taskId)) {
            this.lockOwnerTaskId = taskId;
            addEvent(DeviceLockAcquiredEvent.builder()
                    .taskId(taskId)
                    .acquiredTime(LocalDateTime.now())
                    .build());
        } else {
            addEvent(DeviceLockRejectedEvent.builder()
                    .taskId(taskId)
                    .currentOwner(lockOwnerTaskId)
                    .build());
        }
    }

    public void releaseLock(TaskId taskId) {
        if (lockOwnerTaskId != null && lockOwnerTaskId.equals(taskId)) {
            this.lockOwnerTaskId = null;
        }
    }

    public boolean isLockedBy(TaskId taskId) {
        return taskId != null && taskId.equals(lockOwnerTaskId);
    }
}
