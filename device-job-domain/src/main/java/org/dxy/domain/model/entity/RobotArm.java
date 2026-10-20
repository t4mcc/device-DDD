package org.dxy.domain.model.entity;

import lombok.Getter;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.robot.DiscDropAbnormalEvent;
import org.dxy.domain.event.robot.DiscMoveStartedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.event.robot.DiscReturnedEvent;
import org.dxy.domain.event.robot.ReturnFailedEvent;
import org.dxy.domain.event.robot.ReturnStartedEvent;
import org.dxy.domain.event.robot.RobotStateChangedEvent;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.LocationType;
import org.dxy.type.constant.RobotStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 设备子实体：机械手（单盘限制、状态机、当前目标位置）。
 * <p>设备固定配一个机械手，故作为 {@link org.dxy.domain.model.aggregate.Device} 聚合的子实体；
 * 机械手由所属设备的 {@code deviceId} 标识，不持有独立 id。
 * 行为只改自身状态并**返回**领域事件，由聚合根统一发布（不自持事件缓冲）。</p>
 */
@Getter
public class RobotArm {

    /** 机械手状态：空闲/携带移动中/故障 */
    private RobotStatus status;
    /** 当前携带的光盘（单盘限制，空=空手） */
    private DiscId carryingDiscId;
    /** 当前目标位置（业务坐标） */
    private CarryTarget currentTarget;

    private RobotArm(RobotStatus status, DiscId carryingDiscId, CarryTarget currentTarget) {
        this.status = status != null ? status : RobotStatus.IDLE;
        this.carryingDiscId = carryingDiscId;
        this.currentTarget = currentTarget;
    }

    public static RobotArm create() {
        return new RobotArm(RobotStatus.IDLE, null, null);
    }

    public static RobotArm load(RobotStatus status, DiscId carryingDiscId, CarryTarget currentTarget) {
        return new RobotArm(status, carryingDiscId, currentTarget);
    }

    private RobotStateChangedEvent transitionTo(Long deviceId, RobotStatus newStatus) {
        RobotStatus oldStatus = this.status;
        this.status = newStatus;
        return RobotStateChangedEvent.builder()
                .deviceId(deviceId)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .target(currentTarget)
                .build();
    }

    public List<DomainEvent> pickDisc(Long deviceId, TaskId taskId, DiscId discId, DiscPosition sourceLocation) {
        if (status != RobotStatus.IDLE || carryingDiscId != null) {
            throw new IllegalStateException("Robot is not idle, cannot pick disc");
        }
        this.carryingDiscId = discId;
        DomainEvent state = transitionTo(deviceId, RobotStatus.CARRYING);
        DomainEvent picked = DiscPickedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .sourceLocation(sourceLocation)
                .pickedTime(LocalDateTime.now())
                .build();
        return List.of(state, picked);
    }

    public List<DomainEvent> carryMove(Long deviceId, TaskId taskId, DiscId discId, CarryTarget target) {
        if (carryingDiscId == null) {
            throw new IllegalStateException("Robot carries no disc, cannot move");
        }
        DomainEvent started = DiscMoveStartedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .target(target)
                .build();
        this.currentTarget = target;
        DomainEvent state = transitionTo(deviceId, RobotStatus.CARRYING);
        DomainEvent moved = DiscMovedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .target(target)
                .build();
        return List.of(started, state, moved);
    }

    public List<DomainEvent> placeDisc(Long deviceId, TaskId taskId, DiscId discId, LocationType targetType, Long targetRef) {
        if (carryingDiscId == null || !carryingDiscId.equals(discId)) {
            throw new IllegalStateException("Robot does not carry the disc: " + discId);
        }
        this.carryingDiscId = null;
        DomainEvent state = transitionTo(deviceId, RobotStatus.IDLE);
        DomainEvent placed = DiscPlacedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .targetType(targetType)
                .targetRef(targetRef)
                .placedTime(LocalDateTime.now())
                .build();
        return List.of(state, placed);
    }

    public List<DomainEvent> dropAbnormal(Long deviceId, TaskId taskId, DiscId discId, String abnormalPosition, String errorCode) {
        this.status = RobotStatus.FAULT;
        return List.of(DiscDropAbnormalEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .abnormalPosition(abnormalPosition)
                .errorCode(errorCode)
                .build());
    }

    /** 外部硬件事实（PLC 携带移动完成）更新机械手目标位置。 */
    public List<DomainEvent> arriveAt(Long deviceId, CarryTarget target) {
        RobotStatus oldStatus = this.status;
        this.currentTarget = target;
        return List.of(RobotStateChangedEvent.builder()
                .deviceId(deviceId)
                .oldStatus(oldStatus)
                .newStatus(this.status)
                .target(target)
                .build());
    }

    /** 携带移动失败：机械手进入故障/异常状态（可能掉盘或仍抓着盘）。 */
    public List<DomainEvent> markFault(Long deviceId, String reason) {
        RobotStatus oldStatus = this.status;
        this.status = RobotStatus.FAULT;
        return List.of(RobotStateChangedEvent.builder()
                .deviceId(deviceId)
                .oldStatus(oldStatus)
                .newStatus(RobotStatus.FAULT)
                .target(currentTarget)
                .build());
    }

    /** 机械手归位到安全原点（维护/复位）；携带光盘时禁止归位（闭环安全）。 */
    public List<DomainEvent> home(Long deviceId) {
        if (carryingDiscId != null) {
            throw new IllegalStateException("机械手携带光盘，不能归位");
        }
        RobotStatus oldStatus = this.status;
        this.status = RobotStatus.IDLE;
        this.currentTarget = CarryTarget.home();
        return List.of(RobotStateChangedEvent.builder()
                .deviceId(deviceId)
                .oldStatus(oldStatus)
                .newStatus(RobotStatus.IDLE)
                .target(CarryTarget.home())
                .build());
    }

    /** 清除机械手故障（维护/复位）：FAULT → IDLE。 */
    public List<DomainEvent> clearFault(Long deviceId) {
        if (this.status != RobotStatus.FAULT) {
            return List.of();
        }
        RobotStatus oldStatus = this.status;
        this.status = RobotStatus.IDLE;
        return List.of(RobotStateChangedEvent.builder()
                .deviceId(deviceId)
                .oldStatus(oldStatus)
                .newStatus(RobotStatus.IDLE)
                .target(currentTarget)
                .build());
    }

    public List<DomainEvent> startReturn(Long deviceId, TaskId taskId, DiscId discId, DriveId sourceDriveId, DiscPosition homeLocation) {
        return List.of(ReturnStartedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .sourceDriveId(sourceDriveId)
                .homeLocation(homeLocation)
                .build());
    }

    public List<DomainEvent> finishReturn(Long deviceId, TaskId taskId, DiscId discId, DriveId sourceDriveId, DiscPosition homeLocation) {
        return List.of(DiscReturnedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .sourceDriveId(sourceDriveId)
                .homeLocation(homeLocation)
                .build());
    }

    public List<DomainEvent> failReturn(Long deviceId, TaskId taskId, DiscId discId, String errorCode, String reason) {
        return List.of(ReturnFailedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .errorCode(errorCode)
                .reason(reason)
                .build());
    }
}
