package org.dxy.domain.model.aggregate;

import org.dxy.domain.event.task.DiscMoveFailedEvent;
import org.dxy.domain.event.task.DiscReadyForMoveEvent;
import org.dxy.domain.event.task.DiscMoveSucceededEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.type.constant.RobotStatus;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/12 21:05
 */
public class RobotAggregate extends Aggregate {
    private TaskId taskId;
    private RobotId robotId;
    private RobotStatus status;

    public void assignTask(TaskId taskId) {
        if (status != RobotStatus.IDLE) {
            throw new IllegalStateException("Robot busy");
        }

        this.taskId = taskId;
        this.status = RobotStatus.BUSY;
    }


    public void startMoveDisc(DiscId discId, DriveId driveId) {

        if (status != RobotStatus.BUSY) {
            throw new IllegalStateException("robot not ready");
        }

        // 先不发事件
        addDomainEvent(new DiscReadyForMoveEvent(
                taskId,
                discId,
                driveId
        ));
    }


    public void moveDisc(DiscId discId, DriveId driveId) {

        if(status != RobotStatus.IDLE){
            throw new IllegalArgumentException("robot busy");
        }

        status = RobotStatus.BUSY;
        DiscMoveSucceededEvent event = DiscMoveSucceededEvent.builder()
                .taskId(this.taskId)
                .discId(discId)
                .driveId(driveId)
                .build();
        addDomainEvent(event);
        // TODO 可以考虑异步发送移盘命令？
    }

    public void markMoveSuccess(DiscId discId, DriveId driveId) {
        this.status = RobotStatus.IDLE;

        DiscMoveSucceededEvent event = DiscMoveSucceededEvent.builder()
                .taskId(this.taskId)
                .discId(discId)
                .driveId(driveId)
                .build();

        addDomainEvent(event);
    }


    public void markMoveFailed(DiscId discId, DriveId driveId, String reason) {
        this.status = RobotStatus.IDLE;

        DiscMoveFailedEvent event = DiscMoveFailedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .reason(reason)
                .errorCode("DEVICE_ERROR")
                .build();

        addDomainEvent(event);
    }



}
