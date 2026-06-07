package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.drive.DriveCompletedEvent;
import org.dxy.domain.event.drive.DriveLoadedEvent;
import org.dxy.domain.event.drive.DriveUnloadedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

@Getter
public class Drive extends Aggregate {

    private DriveId driveId;
    private DiscId loadedDiscId;
    private TaskId currentTaskId;

    public Drive(DriveId driveId, DiscId loadedDiscId) {
        this.driveId = driveId;
        this.loadedDiscId = loadedDiscId;
    }

    public void checkIdle() {
        if (loadedDiscId != null) {
            throw new IllegalStateException("Drive is occupied, current disc: " + loadedDiscId);
        }
    }

    public void loadDisc(DiscId discId) {
        checkIdle();
        this.loadedDiscId = discId;
    }

    public void removeDisc() {
        if (loadedDiscId == null) {
            throw new IllegalStateException("Drive is empty, no disc to remove");
        }
        this.loadedDiscId = null;
    }

    public boolean isIdle() {
        return loadedDiscId == null;
    }

    public DiscId currentDisc() {
        return loadedDiscId;
    }

    public void allocateToTask(TaskId taskId) {
        if (loadedDiscId != null) {
            throw new IllegalStateException("Drive is occupied, cannot allocate to task");
        }
        this.currentTaskId = taskId;
    }

    public void confirmLoaded(DiscId discId, TaskId taskId, TaskType taskType) {
        this.loadedDiscId = discId;
        this.currentTaskId = taskId;
        addEvent(DriveLoadedEvent.builder()
                .driveId(driveId)
                .discId(discId)
                .taskId(taskId)
                .taskType(taskType)
                .build());
    }

    public void confirmCompleted(TaskId taskId, TaskType taskType) {
        addEvent(DriveCompletedEvent.builder()
                .driveId(driveId)
                .discId(loadedDiscId)
                .taskId(taskId)
                .taskType(taskType)
                .build());
    }

    public void confirmUnloaded(TaskId taskId) {
        addEvent(DriveUnloadedEvent.builder()
                .driveId(driveId)
                .taskId(taskId)
                .build());
        this.loadedDiscId = null;
        this.currentTaskId = null;
    }
}
