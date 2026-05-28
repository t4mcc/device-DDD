package org.dxy.domain.model.aggregate;

import org.dxy.domain.event.burn.DiscMoveFailedEvent;
import org.dxy.domain.event.burn.DiscMoveStartedEvent;
import org.dxy.domain.event.burn.DiscMoveSucceededEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.type.constant.RobotStatus;

public class Robot extends Aggregate {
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

        addEvent(DiscMoveStartedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    public void moveDisc(DiscId discId, DriveId driveId) {
        if (status != RobotStatus.IDLE) {
            throw new IllegalArgumentException("robot busy");
        }

        status = RobotStatus.BUSY;
        addEvent(DiscMoveSucceededEvent.builder()
                .taskId(this.taskId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    public void markMoveSuccess(DiscId discId, DriveId driveId) {
        this.status = RobotStatus.IDLE;

        addEvent(DiscMoveSucceededEvent.builder()
                .taskId(this.taskId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    public void markMoveFailed(DiscId discId, DriveId driveId, String reason) {
        this.status = RobotStatus.IDLE;

        addEvent(DiscMoveFailedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .errorCode("DEVICE_ERROR")
                .errorReason(reason)
                .build());
    }
}
