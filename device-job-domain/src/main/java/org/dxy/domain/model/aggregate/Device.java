package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.device.DeviceLockRejectedEvent;
import org.dxy.domain.event.device.DeviceLockReleasedEvent;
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

/**
 * 聚合根：滚筒设备（执行权锁、转筒旋转状态、空间布局、坐标标定）。
 * <p>转筒（可旋转盘桶）是设备内部机构：6 列圆周均分 60°，
 * 机械手固定，旋转转筒使目标列对准机械手。</p>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Device extends Aggregate {

    private DeviceId deviceId;
    private String ip;
    private Integer port;
    /** 设备型号（注册时由 PLC 上报，决定 layout 默认配置） */
    private String model;
    private DeviceStatus status;
    /** 转筒状态：旋转中 / 静止锁定 */
    private DrumStatus drumStatus;
    /** 当前对准机械手的列（0 基） */
    private Integer currentColumn;
    private TaskId lockOwnerTaskId;
    private DeviceLayout layout;
    private Map<Integer, Integer> axisMap;

    /**
     * 注册设备：PLC 上报型号，按型号默认配置（layout）建档。
     */
    public static Device register(DeviceId deviceId, String ip, Integer port, String model, DeviceLayout layout) {
        Device device = Device.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .model(model)
                .status(DeviceStatus.ONLINE)
                .drumStatus(DrumStatus.LOCKED)
                .currentColumn(0)
                .layout(layout != null ? layout : DeviceLayout.standard())
                .axisMap(new HashMap<>())
                .build();
        device.addEvent(DeviceRegisteredEvent.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .model(model)
                .build());
        return device;
    }

    public static Device load(DeviceId deviceId, String ip, Integer port, String model, DeviceStatus status,
                              DrumStatus drumStatus, Integer currentColumn,
                              TaskId lockOwnerTaskId, DeviceLayout layout) {
        return Device.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .model(model)
                .status(status)
                .drumStatus(drumStatus != null ? drumStatus : DrumStatus.LOCKED)
                .currentColumn(currentColumn)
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

    /**
     * 转筒旋转：把目标列转到对准机械手的位置。
     * <p>前置：机械手处于安全高度、持设备执行权（由 Saga 保证）。</p>
     */
    public void rotateDrum(TaskId taskId, Integer targetColumn) {
        int columns = layout != null ? layout.columns() : 6;
        if (targetColumn == null || targetColumn < 0 || targetColumn >= columns) {
            throw new IllegalArgumentException("非法列号: " + targetColumn + "（有效范围 0.." + (columns - 1) + "）");
        }
        Integer from = this.currentColumn;
        this.drumStatus = DrumStatus.ROTATING;
        this.currentColumn = targetColumn;
        this.drumStatus = DrumStatus.LOCKED;
        addEvent(DrumRotatedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .fromColumn(from)
                .toColumn(targetColumn)
                .rotatedTime(LocalDateTime.now())
                .build());
    }

    /** 当前列是否已对准机械手。 */
    public boolean isAlignedTo(Integer column) {
        return currentColumn != null && currentColumn.equals(column);
    }

    /** 转筒归位到默认列（维护/复位）。 */
    public void homeDrum(TaskId taskId) {
        if (currentColumn == null || currentColumn != 0) {
            rotateDrum(taskId, 0);
        }
    }

    public void acquireLock(TaskId taskId) {
        if (lockOwnerTaskId == null || lockOwnerTaskId.equals(taskId)) {
            this.lockOwnerTaskId = taskId;
            addEvent(DeviceLockAcquiredEvent.builder()
                    .taskId(taskId)
                    .deviceId(deviceId)
                    .acquiredTime(LocalDateTime.now())
                    .build());
        } else {
            addEvent(DeviceLockRejectedEvent.builder()
                    .taskId(taskId)
                    .deviceId(deviceId)
                    .currentOwner(lockOwnerTaskId)
                    .build());
        }
    }

    public void releaseLock(TaskId taskId) {
        if (lockOwnerTaskId != null && lockOwnerTaskId.equals(taskId)) {
            this.lockOwnerTaskId = null;
            addEvent(DeviceLockReleasedEvent.builder()
                    .taskId(taskId)
                    .deviceId(deviceId)
                    .releasedTime(LocalDateTime.now())
                    .build());
        }
    }

    public boolean isLockedBy(TaskId taskId) {
        return taskId != null && taskId.equals(lockOwnerTaskId);
    }
}
