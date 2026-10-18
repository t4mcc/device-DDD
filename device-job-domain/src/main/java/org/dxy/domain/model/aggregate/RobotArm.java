package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.robot.DiscDropAbnormalEvent;
import org.dxy.domain.event.robot.DiscMoveStartedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.event.robot.DiscReturnedEvent;
import org.dxy.domain.event.robot.ReturnFailedEvent;
import org.dxy.domain.event.robot.ReturnStartedEvent;
import org.dxy.domain.event.robot.RobotStateChangedEvent;
import org.dxy.domain.model.vo.MotionTarget;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.LocationType;
import org.dxy.type.constant.RobotStatus;

import java.time.LocalDateTime;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class RobotArm extends Aggregate {

    private RobotId robotId;
    private RobotStatus status;
    private DiscId carryingDiscId;
    private Integer zPosition;

    public static RobotArm create(RobotId robotId) {
        return RobotArm.builder()
                .robotId(robotId)
                .status(RobotStatus.IDLE)
                .build();
    }

    public static RobotArm load(RobotId robotId, RobotStatus status, DiscId carryingDiscId, Integer zPosition) {
        return RobotArm.builder()
                .robotId(robotId)
                .status(status)
                .carryingDiscId(carryingDiscId)
                .zPosition(zPosition)
                .build();
    }

    private void transitionTo(RobotStatus newStatus) {
        RobotStatus oldStatus = this.status;
        this.status = newStatus;
        addEvent(RobotStateChangedEvent.builder()
                .robotId(robotId)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .build());
    }

    public void pickDisc(TaskId taskId, DiscId discId, DiscPosition sourceLocation) {
        if (status != RobotStatus.IDLE || carryingDiscId != null) {
            throw new IllegalStateException("Robot is not idle, cannot pick disc");
        }
        this.carryingDiscId = discId;
        transitionTo(RobotStatus.CARRYING);
        addEvent(DiscPickedEvent.builder()
                .taskId(taskId)
                .robotId(robotId)
                .discId(discId)
                .sourceLocation(sourceLocation)
                .pickedTime(LocalDateTime.now())
                .build());
    }

    public void carryMove(Long deviceId, TaskId taskId, DiscId discId, MotionTarget target) {
        if (carryingDiscId == null) {
            throw new IllegalStateException("Robot carries no disc, cannot move");
        }
        int targetZ = target.z();
        addEvent(DiscMoveStartedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .targetZ(targetZ)
                .build());
        this.zPosition = targetZ;
        transitionTo(RobotStatus.CARRYING);
        addEvent(DiscMovedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .targetZ(targetZ)
                .build());
    }

    public void placeDisc(TaskId taskId, DiscId discId, LocationType targetType, Long targetRef) {
        if (carryingDiscId == null || !carryingDiscId.equals(discId)) {
            throw new IllegalStateException("Robot does not carry the disc: " + discId);
        }
        this.carryingDiscId = null;
        transitionTo(RobotStatus.IDLE);
        addEvent(DiscPlacedEvent.builder()
                .taskId(taskId)
                .robotId(robotId)
                .discId(discId)
                .targetType(targetType)
                .targetRef(targetRef)
                .placedTime(LocalDateTime.now())
                .build());
    }

    public void dropAbnormal(TaskId taskId, DiscId discId, String abnormalPosition, String errorCode) {
        this.status = RobotStatus.FAULT;
        addEvent(DiscDropAbnormalEvent.builder()
                .taskId(taskId)
                .robotId(robotId)
                .discId(discId)
                .abnormalPosition(abnormalPosition)
                .errorCode(errorCode)
                .build());
    }

    /** 外部硬件事实（PLC 携带移动完成）更新机械手 Z 轴位置。 */
    public void arriveAt(Integer z) {
        RobotStatus oldStatus = this.status;
        this.zPosition = z;
        addEvent(RobotStateChangedEvent.builder()
                .robotId(robotId)
                .oldStatus(oldStatus)
                .newStatus(this.status)
                .zPosition(z)
                .build());
    }

    /** 应用层按运动目标更新机械手位置（不解读 Z 数值）。 */
    public void arriveAt(MotionTarget target) {
        arriveAt(target.z());
    }

    /** 携带移动失败：机械手进入故障/异常状态（可能掉盘或仍抓着盘）。 */
    public void markFault(String reason) {
        RobotStatus oldStatus = this.status;
        this.status = RobotStatus.FAULT;
        addEvent(RobotStateChangedEvent.builder()
                .robotId(robotId)
                .oldStatus(oldStatus)
                .newStatus(RobotStatus.FAULT)
                .build());
    }

    /** 机械手归位到安全原点（维护/复位）；携带光盘时禁止归位（闭环安全）。 */
    public void home() {
        if (carryingDiscId != null) {
            throw new IllegalStateException("机械手携带光盘，不能归位");
        }
        RobotStatus oldStatus = this.status;
        this.status = RobotStatus.IDLE;
        this.zPosition = 0;
        addEvent(RobotStateChangedEvent.builder()
                .robotId(robotId)
                .oldStatus(oldStatus)
                .newStatus(RobotStatus.IDLE)
                .zPosition(0)
                .build());
    }

    /** 清除机械手故障（维护/复位）：FAULT → IDLE。 */
    public void clearFault() {
        if (this.status != RobotStatus.FAULT) {
            return;
        }
        RobotStatus oldStatus = this.status;
        this.status = RobotStatus.IDLE;
        addEvent(RobotStateChangedEvent.builder()
                .robotId(robotId)
                .oldStatus(oldStatus)
                .newStatus(RobotStatus.IDLE)
                .zPosition(this.zPosition)
                .build());
    }

    public void startReturn(Long deviceId, TaskId taskId, DiscId discId, DriveId sourceDriveId, DiscPosition homeLocation) {
        addEvent(ReturnStartedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .sourceDriveId(sourceDriveId)
                .homeLocation(homeLocation)
                .build());
    }

    public void finishReturn(Long deviceId, TaskId taskId, DiscId discId, DriveId sourceDriveId, DiscPosition homeLocation) {
        addEvent(DiscReturnedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .sourceDriveId(sourceDriveId)
                .homeLocation(homeLocation)
                .build());
    }

    public void failReturn(Long deviceId, TaskId taskId, DiscId discId, String errorCode, String reason) {
        addEvent(ReturnFailedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .discId(discId)
                .errorCode(errorCode)
                .reason(reason)
                .build());
    }
}
