package org.dxy.domain.model.entity;

import org.dxy.domain.model.vo.id.DeviceId;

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
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.domain.model.vo.RobotStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 设备子实体：机械手（单盘限制、状态机、当前目标位置）。
 * <p>设备固定配一个机械手，故作为 {@link org.dxy.domain.model.aggregate.Device} 聚合的子实体；
 * 机械手由所属设备的 {@code deviceId} 标识，不持有独立 id。
 * 行为只改自身状态并返回领域事件，由聚合根统一发布（不自持事件缓冲）。</p>
 */
@Getter
public class RobotArm {

    /** 机械手状态：空闲/携带移动/故障 */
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

    /** 创建空闲机械手。 */
    public static RobotArm create() {
        return new RobotArm(RobotStatus.IDLE, null, null);
    }

    /**
     * 从持久化状态还原机械手。
     *
     * @param status         机械手状态
     * @param carryingDiscId 当前携带光盘ID，可为空
     * @param currentTarget  当前目标位置，可为空
     * @return 还原后的机械手
     */
    public static RobotArm load(RobotStatus status, DiscId carryingDiscId, CarryTarget currentTarget) {
        return new RobotArm(status, carryingDiscId, currentTarget);
    }

    /** 切换机械手状态并返回状态变更事件。 */
    private RobotStateChangedEvent transitionTo(DeviceId deviceId, RobotStatus newStatus) {
        RobotStatus oldStatus = this.status;
        this.status = newStatus;
        return RobotStateChangedEvent.builder()
                .deviceId(deviceId)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .target(currentTarget)
                .build();
    }

    /**
     * 抓取光盘：要求机械手空闲，成功后进入携带状态。
     *
     * @param deviceId       设备ID
     * @param taskId         任务ID
     * @param discId         光盘ID
     * @param sourceLocation 源槽位坐标
     * @return 状态变更与抓盘事件
     */
    /** 校验机械手是否可抓盘。 */
    public void validatePickDisc() {
        if (status != RobotStatus.IDLE || carryingDiscId != null) {
            throw new DomainException("Robot is not idle, cannot pick disc");
        }
    }

    public List<DomainEvent> pickDisc(DeviceId deviceId, TaskId taskId, DiscId discId, DiscPosition sourceLocation) {
        validatePickDisc();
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

    /**
     * 携带光盘移动：要求机械手已持盘，更新目标位置。
     *
     * @param deviceId 设备ID
     * @param taskId   任务ID
     * @param discId   光盘ID
     * @param target   目标位置
     * @return 移动开始、状态变更与移动完成事件
     */
    public List<DomainEvent> carryMove(DeviceId deviceId, TaskId taskId, DiscId discId, CarryTarget target) {
        if (carryingDiscId == null) {
            throw new DomainException("Robot carries no disc, cannot move");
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

    /**
     * 放置光盘：要求机械手携带的正是该光盘，成功后恢复空闲。
     *
     * @param deviceId   设备ID
     * @param taskId     任务ID
     * @param discId     光盘ID
     * @param targetType 目标类型（盘匣槽位/光驱）
     * @param targetRef  目标引用（槽位索引或光驱ID）
     * @return 状态变更与放盘事件
     */
    public List<DomainEvent> placeDisc(DeviceId deviceId, TaskId taskId, DiscId discId, LocationType targetType, Long targetRef) {
        if (carryingDiscId == null || !carryingDiscId.equals(discId)) {
            throw new DomainException("Robot does not carry the disc: " + discId);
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

    /**
     * 记录掉盘/卡盘异常，机械手进入故障状态。
     *
     * @param deviceId         设备ID
     * @param taskId           任务ID
     * @param discId           光盘ID
     * @param abnormalPosition 异常位置
     * @param errorCode        错误码
     * @return 掉盘异常事件
     */
    public List<DomainEvent> dropAbnormal(DeviceId deviceId, TaskId taskId, DiscId discId, String abnormalPosition, String errorCode) {
        this.status = RobotStatus.FAULT;
        return List.of(DiscDropAbnormalEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .abnormalPosition(abnormalPosition)
                .errorCode(errorCode)
                .build());
    }

    /**
     * 移动机械手到指定位置，更新当前目标位置。
     *
     * @param deviceId 设备ID
     * @param target   目标位置
     * @return 状态变更事件
     */
    public List<DomainEvent> moveTo(DeviceId deviceId, CarryTarget target) {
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
    public List<DomainEvent> markFault(DeviceId deviceId, String reason) {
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
    /** 校验机械手是否可归位。 */
    public void validateHome() {
        if (carryingDiscId != null) {
            throw new DomainException("机械手携带光盘，不能归位");
        }
    }

    public List<DomainEvent> home(DeviceId deviceId) {
        validateHome();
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
    public List<DomainEvent> clearFault(DeviceId deviceId) {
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

    /**
     * 记录光盘归还开始。
     *
     * @param deviceId       设备ID
     * @param taskId         任务ID
     * @param discId         光盘ID
     * @param sourceDriveId  源光驱ID
     * @param homeLocation   光盘原位坐标
     * @return 归还开始事件
     */
    public List<DomainEvent> startReturn(DeviceId deviceId, TaskId taskId, DiscId discId, DriveId sourceDriveId, DiscPosition homeLocation) {
        return List.of(ReturnStartedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .sourceDriveId(sourceDriveId)
                .homeLocation(homeLocation)
                .build());
    }

    /**
     * 记录光盘归还完成。
     *
     * @param deviceId       设备ID
     * @param taskId         任务ID
     * @param discId         光盘ID
     * @param sourceDriveId  源光驱ID
     * @param homeLocation   光盘原位坐标
     * @return 归还完成事件
     */
    public List<DomainEvent> finishReturn(DeviceId deviceId, TaskId taskId, DiscId discId, DriveId sourceDriveId, DiscPosition homeLocation) {
        return List.of(DiscReturnedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .sourceDriveId(sourceDriveId)
                .homeLocation(homeLocation)
                .build());
    }

    /**
     * 记录光盘归还失败。
     *
     * @param deviceId  设备ID
     * @param taskId    任务ID
     * @param discId    光盘ID
     * @param errorCode 错误码
     * @param reason    失败原因
     * @return 归还失败事件
     */
    public List<DomainEvent> failReturn(DeviceId deviceId, TaskId taskId, DiscId discId, String errorCode, String reason) {
        return List.of(ReturnFailedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .errorCode(errorCode)
                .reason(reason)
                .build());
    }
}
