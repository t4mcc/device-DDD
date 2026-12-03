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
import org.dxy.domain.event.robot.RobotArmMovedEvent;
import org.dxy.domain.event.robot.RobotStateChangedEvent;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.domain.model.vo.RobotStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 设备子实体：机械手（状态机）。
 * <p>设备固定配一个机械手，故作为 {@link org.dxy.domain.model.aggregate.Device} 聚合的子实体；
 * 机械手由所属设备的 {@code deviceId} 标识，不持有独立 id。</p>
 * <p>机械手只维护自身运行状态；光盘在哪里、是否被携带由 {@code Disc} 的当前位置权威维护，
 * 搬运目标属于业务调度信息，随命令/流程传递，不在机械手上落库。</p>
 * <p>行为只改自身状态并返回领域事件，由聚合根统一发布（不自持事件缓冲）。</p>
 */
@Getter
public class RobotArm {

    /** 机械手状态：空闲/携带移动/故障 */
    private RobotStatus status;

    private RobotArm(RobotStatus status) {
        this.status = status != null ? status : RobotStatus.IDLE;
    }

    /** 创建空闲机械手。 */
    public static RobotArm create() {
        return new RobotArm(RobotStatus.IDLE);
    }

    /**
     * 从持久化状态还原机械手。
     *
     * @param status 机械手状态
     * @return 还原后的机械手
     */
    public static RobotArm load(RobotStatus status) {
        return new RobotArm(status);
    }

    /** 切换机械手状态并返回状态变更事件。 */
    private RobotStateChangedEvent transitionTo(DeviceId deviceId, RobotStatus newStatus) {
        RobotStatus oldStatus = this.status;
        this.status = newStatus;
        return RobotStateChangedEvent.builder()
                .deviceId(deviceId)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .build();
    }

    /** 校验机械手是否可抓盘。 */
    public void validatePickDisc() {
        if (status != RobotStatus.IDLE) {
            throw new DomainException("Robot is not idle, cannot pick disc");
        }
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
    public List<DomainEvent> pickDisc(DeviceId deviceId, TaskId taskId, DiscId discId, DiscPosition sourceLocation) {
        validatePickDisc();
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
     * 携带光盘移动：要求机械手处于携带状态；目标只随事件传递，不落为机械手状态。
     *
     * @param deviceId 设备ID
     * @param taskId   任务ID
     * @param discId   光盘ID
     * @param target   目标位置
     * @return 移动开始、状态变更与移动完成事件
     */
    public List<DomainEvent> carryMove(DeviceId deviceId, TaskId taskId, DiscId discId, CarryTarget target) {
        if (status != RobotStatus.CARRYING) {
            throw new DomainException("Robot carries no disc, cannot move");
        }
        DomainEvent started = DiscMoveStartedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .target(target)
                .build();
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
     * 放置光盘：要求机械手处于携带状态，成功后恢复空闲。
     *
     * @param deviceId   设备ID
     * @param taskId     任务ID
     * @param discId     光盘ID
     * @param targetType 目标类型（盘匣槽位/光驱）
     * @param targetRef  目标引用（槽位索引或光驱ID）
     * @return 状态变更与放盘事件
     */
    public List<DomainEvent> placeDisc(DeviceId deviceId, TaskId taskId, DiscId discId, LocationType targetType, Long targetRef) {
        if (status != RobotStatus.CARRYING) {
            throw new DomainException("Robot carries no disc, cannot place: " + discId);
        }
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
     * 移动机械手到指定位置：只记录“已移动”事实，不改变机械手状态、不保存目标。
     *
     * @param deviceId 设备ID
     * @param target   目标位置
     * @return 机械手移动完成事件
     */
    public List<DomainEvent> moveTo(DeviceId deviceId, CarryTarget target) {
        return List.of(RobotArmMovedEvent.builder()
                .deviceId(deviceId)
                .target(target)
                .build());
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

    /** 携带移动失败：机械手进入故障/异常状态。 */
    public List<DomainEvent> markFault(DeviceId deviceId, String reason) {
        RobotStatus oldStatus = this.status;
        this.status = RobotStatus.FAULT;
        return List.of(RobotStateChangedEvent.builder()
                .deviceId(deviceId)
                .oldStatus(oldStatus)
                .newStatus(RobotStatus.FAULT)
                .build());
    }

    /** 校验机械手是否可归位。 */
    public void validateHome() {
        if (status == RobotStatus.CARRYING) {
            throw new DomainException("机械手携带光盘，不能归位");
        }
    }

    /** 机械手归位到安全原点（维护/复位）；携带光盘时禁止归位（闭环安全）。 */
    public List<DomainEvent> home(DeviceId deviceId) {
        validateHome();
        RobotStatus oldStatus = this.status;
        this.status = RobotStatus.IDLE;
        return List.of(RobotStateChangedEvent.builder()
                .deviceId(deviceId)
                .oldStatus(oldStatus)
                .newStatus(RobotStatus.IDLE)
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
