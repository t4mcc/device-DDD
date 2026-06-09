package org.dxy.domain.model.aggregate;

import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.type.constant.RobotStatus;

public class Robot extends Aggregate {

    private RobotId robotId;
    private RobotStatus status;

    public Robot(RobotId robotId, RobotStatus status) {
        this.robotId = robotId;
        this.status = status;
    }

    public void startMove() {
        if (status != RobotStatus.IDLE) {
            throw new IllegalStateException("Robot not idle, current status: " + status);
        }
        this.status = RobotStatus.BUSY;
    }

    public void completeMove() {
        if (status != RobotStatus.BUSY) {
            throw new IllegalStateException("Robot not busy, current status: " + status);
        }
        this.status = RobotStatus.IDLE;
    }

    public void failMove() {
        this.status = RobotStatus.ERROR;
    }

    public boolean isIdle() {
        return status == RobotStatus.IDLE;
    }

    public RobotId getRobotId() { return robotId; }
    public RobotStatus getStatus() { return status; }
}
