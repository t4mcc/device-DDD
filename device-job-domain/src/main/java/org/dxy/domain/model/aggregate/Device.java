package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.device.DeviceActivatedEvent;
import org.dxy.domain.event.device.DeviceDeactivatedEvent;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.device.DeviceLockRejectedEvent;
import org.dxy.domain.event.device.DeviceLockReleasedEvent;
import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.domain.event.device.DeviceStatusChangedEvent;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.entity.RobotArm;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.DeviceStatus;
import org.dxy.type.constant.LocationType;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 聚合根：滚筒设备（执行权锁、转筒、机械手、激活状态）。
 * <p>转筒 {@link Drum} 与机械手 {@link RobotArm} 都是设备内部机构（1:1），建模为子实体；
 * 子实体只改自身状态并返回事件，由本聚合根统一发布。</p>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Device extends Aggregate {

    /** 设备ID */
    private DeviceId deviceId;
    /** PLC 通信地址（IP） */
    private String ip;
    /** PLC 通信端口 */
    private Integer port;
    /** 设备型号（注册时由 PLC 上报，决定转筒几何与光驱数量） */
    private DeviceModel model;
    /** 设备运行状态：在线/离线/故障 */
    private DeviceStatus status;
    /** 是否已激活（不变式：未激活不能下发任务；拦截由应用/调度入口负责） */
    private boolean activated;
    /** 设备执行权持有者（null=空闲；规则3软件互斥） */
    private TaskId lockOwnerTaskId;
    /** 转筒子实体（几何结构 + 旋转运行态） */
    private Drum drum;
    /** 机械手子实体（设备固定配一个机械手） */
    private RobotArm robot;

    /**
     * 注册设备：PLC 上报型号，按型号默认配置建档（转筒由型号决定）。
     */
    public static Device register(DeviceId deviceId, String ip, Integer port, DeviceModel model) {
        Drum drum = model != null ? model.drum() : Drum.standard();
        Device device = Device.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .model(model)
                .status(DeviceStatus.ONLINE)
                .activated(false)
                .drum(drum)
                .robot(RobotArm.create())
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
                              boolean activated, TaskId lockOwnerTaskId, Drum drum, RobotArm robot) {
        return Device.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .model(model)
                .status(status)
                .activated(activated)
                .lockOwnerTaskId(lockOwnerTaskId)
                .drum(drum != null ? drum : Drum.standard())
                .robot(robot != null ? robot : RobotArm.create())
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

    /** 转筒归位到默认列（维护/复位）。 */
    public void homeDrum(TaskId taskId) {
        if (!drum.isAlignedTo(0)) {
            rotateDrum(taskId, 0);
        }
    }

    // ── 机械手行为（子实体 → 聚合根发布事件） ──────────────────

    public void pickDisc(TaskId taskId, DiscId discId, DiscPosition sourceLocation) {
        addAll(robot.pickDisc(deviceId.value(), taskId, discId, sourceLocation));
    }

    public void carryMove(TaskId taskId, DiscId discId, CarryTarget target) {
        addAll(robot.carryMove(deviceId.value(), taskId, discId, target));
    }

    public void placeDisc(TaskId taskId, DiscId discId, LocationType targetType, Long targetRef) {
        addAll(robot.placeDisc(deviceId.value(), taskId, discId, targetType, targetRef));
    }

    public void robotDropAbnormal(TaskId taskId, DiscId discId, String abnormalPosition, String errorCode) {
        addAll(robot.dropAbnormal(deviceId.value(), taskId, discId, abnormalPosition, errorCode));
    }

    /** 外部硬件事实（PLC 携带移动完成）更新机械手目标位置。 */
    public void robotArriveAt(CarryTarget target) {
        addAll(robot.arriveAt(deviceId.value(), target));
    }

    public void markRobotFault(String reason) {
        addAll(robot.markFault(deviceId.value(), reason));
    }

    public void homeRobotArm() {
        addAll(robot.home(deviceId.value()));
    }

    public void clearRobotFault() {
        addAll(robot.clearFault(deviceId.value()));
    }

    public void startReturn(TaskId taskId, DiscId discId, DriveId sourceDriveId, DiscPosition homeLocation) {
        addAll(robot.startReturn(deviceId.value(), taskId, discId, sourceDriveId, homeLocation));
    }

    public void finishReturn(TaskId taskId, DiscId discId, DriveId sourceDriveId, DiscPosition homeLocation) {
        addAll(robot.finishReturn(deviceId.value(), taskId, discId, sourceDriveId, homeLocation));
    }

    public void failReturn(TaskId taskId, DiscId discId, String errorCode, String reason) {
        addAll(robot.failReturn(deviceId.value(), taskId, discId, errorCode, reason));
    }

    private void addAll(List<DomainEvent> events) {
        for (DomainEvent event : events) {
            addEvent(event);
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
