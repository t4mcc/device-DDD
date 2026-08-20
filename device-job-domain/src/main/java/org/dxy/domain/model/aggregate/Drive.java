package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.drive.DriveCompletedEvent;
import org.dxy.domain.event.drive.DriveLoadedEvent;
import org.dxy.domain.event.drive.DriveOccupiedEvent;
import org.dxy.domain.event.drive.DriveUnloadedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.DriveStatus;
import org.dxy.type.constant.TaskType;

@Getter
public class Drive extends Aggregate {

    private DriveId driveId;
    private DriveStatus status;
    private DiscId loadedDiscId;

    public Drive(DriveId driveId, DriveStatus status, DiscId loadedDiscId) {
        this.driveId = driveId;
        this.status = status;
        this.loadedDiscId = loadedDiscId;
    }

    public void checkIdle() {
        if (status != DriveStatus.IDLE) {
            throw new IllegalStateException("Drive is not idle, status: " + status);
        }
    }

    public void loadDisc(DiscId discId) {
        checkIdle();
        this.status = DriveStatus.BUSY;
        this.loadedDiscId = discId;
    }

    public void removeDisc() {
        if (status == DriveStatus.IDLE) {
            throw new IllegalStateException("Drive is idle, no disc to remove");
        }
        this.status = DriveStatus.IDLE;
        this.loadedDiscId = null;
    }

    public boolean isIdle() {
        return status == DriveStatus.IDLE;
    }

    public DiscId currentDisc() {
        return loadedDiscId;
    }

    public void occupy() {
        if (status != DriveStatus.IDLE) {
            throw new IllegalStateException("Drive is not idle, cannot occupy");
        }
        addEvent(DriveOccupiedEvent.builder()
                .driveId(driveId)
                .build());
    }

    public void confirmLoaded(DiscId discId, TaskId taskId, TaskType taskType) {
        this.status = DriveStatus.BUSY;
        this.loadedDiscId = discId;
        addEvent(DriveLoadedEvent.builder()
                .driveId(driveId)
                .discId(discId)
                .taskId(taskId)
                .taskType(taskType)
                .build());
    }

    public void confirmCompleted(DiscId discId, TaskId taskId, TaskType taskType) {
        addEvent(DriveCompletedEvent.builder()
                .driveId(driveId)
                .discId(discId)
                .taskId(taskId)
                .taskType(taskType)
                .build());
    }

    public void confirmUnloaded(TaskId taskId) {
        addEvent(DriveUnloadedEvent.builder()
                .driveId(driveId)
                .taskId(taskId)
                .build());
        this.status = DriveStatus.IDLE;
        this.loadedDiscId = null;
    }
}
