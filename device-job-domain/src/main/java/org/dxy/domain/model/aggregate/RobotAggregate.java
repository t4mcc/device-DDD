package org.dxy.domain.model.aggregate;

import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.task.DiscMovedEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.SlotId;
import org.dxy.type.constant.RobotStatus;

import java.util.ArrayList;
import java.util.List;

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
        if(status != RobotStatus.IDLE){
            throw new IllegalStateException("Robot busy");
        }
        this.taskId = taskId;
        this.status = RobotStatus.BUSY;
    }

    public void moveDisc(DiscId discId, DriveId driveId) {

        if(status != RobotStatus.IDLE){
            throw new IllegalArgumentException("robot busy");
        }

        status = RobotStatus.BUSY;
        DiscMovedEvent event = DiscMovedEvent.builder()
                .taskId(this.taskId)
                .discId(discId)
                .driveId(driveId)
                .build();
        addDomainEvent(event);
        // TODO 可以考虑异步发送移盘命令？

    }



}
