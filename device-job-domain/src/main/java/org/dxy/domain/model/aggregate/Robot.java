package org.dxy.domain.model.aggregate;

import org.dxy.domain.model.vo.id.TaskId;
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
}
