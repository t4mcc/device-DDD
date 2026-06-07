package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.disc.DiscLoadedToDriveEvent;
import org.dxy.domain.event.disc.DiscReturnedToSlotEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.TaskType;

@Getter
public class Disc extends Aggregate {

    private DiscId discId;
    private DiscStatus status;
    private TaskId taskId;

    public Disc(DiscId discId, DiscStatus status, TaskId taskId) {
        this.discId = discId;
        this.status = status;
        this.taskId = taskId;
    }

    public void release() {
        if (this.status == DiscStatus.AVAILABLE) {
            return;
        }
        this.status = DiscStatus.AVAILABLE;
        this.taskId = null;
    }

    public void allocateToTask(TaskId taskId) {
        if (this.status != DiscStatus.AVAILABLE) {
            throw new IllegalStateException("Disc not available: " + this.status);
        }
        this.status = DiscStatus.ALLOCATED;
        this.taskId = taskId;
    }

    public void confirmMoved(DriveId driveId, TaskType taskType) {
        addEvent(DiscLoadedToDriveEvent.builder()
                .discId(discId)
                .driveId(driveId)
                .taskId(taskId)
                .taskType(taskType)
                .build());
    }

    public void confirmReturned(TaskId taskId, TaskType taskType) {
        DiscId capturedDiscId = this.discId;
        this.status = DiscStatus.AVAILABLE;
        this.taskId = null;
        addEvent(DiscReturnedToSlotEvent.builder()
                .discId(capturedDiscId)
                .taskId(taskId)
                .taskType(taskType)
                .build());
    }
}
