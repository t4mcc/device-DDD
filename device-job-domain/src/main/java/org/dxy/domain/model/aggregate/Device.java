package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.device.DeviceActivatedEvent;
import org.dxy.domain.event.device.DeviceDeactivatedEvent;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.device.DeviceLockRejectedEvent;
import org.dxy.domain.event.device.DeviceLockReleasedEvent;
import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.domain.event.device.DeviceStatusChangedEvent;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.vo.AxisCalibration;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DeviceLayout;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.MotionTarget;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.DeviceStatus;

import java.time.LocalDateTime;

/**
 * 聚合根：滚筒设备（执行权锁、转筒旋转状态、空间布局、坐标标定）。
 * <p>转筒（可旋转盘桶）是设备内部机构，建模为子实体 {@link Drum}：6 列圆周均分 60°，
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
    private DeviceModel model;
    private DeviceStatus status;
    /** 是否已激活（不变式：未激活不能下发任务；拦截由应用/调度入口负责） */
    private boolean activated;
    private TaskId lockOwnerTaskId;
    private DeviceLayout layout;
    /** 转筒子实体（几何结构 + 旋转运行态） */
    private Drum drum;

    /**
     * 注册设备：PLC 上报型号，按型号默认配置（layout）建档。
     */
    public static Device register(DeviceId deviceId, String ip, Integer port, DeviceModel model, DeviceLayout layout) {
        DeviceLayout effectiveLayout = layout != null
                ? layout
                : (model != null ? model.layout() : DeviceLayout.standard());
        Device device = Device.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .model(model)
                .status(DeviceStatus.ONLINE)
                .activated(false)
                .layout(effectiveLayout)
                .drum(Drum.of(effectiveLayout))
                .build();
        device.addEvent(DeviceRegisteredEvent.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .model(model)
                .build());
        return device;
    }

    public static Device load(DeviceId deviceId, String ip, Integer port, DeviceModel model, DeviceStatus status,
                              boolean activated, TaskId lockOwnerTaskId, DeviceLayout layout, Drum drum) {
        DeviceLayout effectiveLayout = layout != null ? layout : DeviceLayout.standard();
        return Device.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .model(model)
                .status(status)
                .activated(activated)
                .lockOwnerTaskId(lockOwnerTaskId)
                .layout(effectiveLayout)
                .drum(drum != null ? drum : Drum.of(effectiveLayout))
                .build();
    }

    /** 激活设备（幂等）。 */
    public void activate() {
        if (!activated) {
            this.activated = true;
            addEvent(DeviceActivatedEvent.builder()
                    .deviceId(deviceId)
                    .activatedTime(LocalDateTime.now())
                    .build());
        }
    }

    /** 停用设备（幂等）。 */
    public void deactivate() {
        if (activated) {
            this.activated = false;
            addEvent(DeviceDeactivatedEvent.builder()
                    .deviceId(deviceId)
                    .deactivatedTime(LocalDateTime.now())
                    .build());
        }
    }

    /**
     * 该设备当前是否允许接收新任务（聚合自身不变式）。
     * <p>当前判据：已激活；后续运行模式、互锁、故障、执行权锁等
     * 只依赖本聚合的条件都应收敛到这里，而不是外置成领域服务。</p>
     */
    public boolean canDispatch() {
        return activated;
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
        int from = drum.rotateTo(targetColumn);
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
        return drum.isAlignedTo(column);
    }

    /**
     * 把业务搬运目标解析为运动目标（Z 轴由型号标定决定）。
     * <p>应用层无需知道 Z 的计算规则。</p>
     */
    public MotionTarget motionTo(CarryTarget target) {
        if (model == null) {
            throw new IllegalStateException("设备型号缺失，无法解析运动目标");
        }
        AxisCalibration calibration = model.getCalibration();
        int z = target.isDrive()
                ? calibration.zForDrive(target.driveId())
                : calibration.zForSlot(target.position().layer(), target.position().slot());
        return new MotionTarget(z);
    }

    /** 转筒归位到默认列（维护/复位）。 */
    public void homeDrum(TaskId taskId) {
        if (!drum.isAlignedTo(0)) {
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
