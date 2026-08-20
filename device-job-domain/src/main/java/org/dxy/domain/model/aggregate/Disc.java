package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.disc.DiscAllocatedEvent;
import org.dxy.domain.event.disc.DiscLoadedToDriveEvent;
import org.dxy.domain.event.disc.DiscReturnedToSlotEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.TaskType;

@Getter
public class Disc extends Aggregate {

    private DiscId discId;
    private DiscStatus status;
    private DeviceId deviceId;
    private MagazineId magazineId;

    public Disc(DiscId discId, DiscStatus status, DeviceId deviceId, MagazineId magazineId) {
        this.discId = discId;
        this.status = status;
        this.deviceId = deviceId;
        this.magazineId = magazineId;
    }

    public void release() {
        if (this.status == DiscStatus.AVAILABLE) {
            return;
        }
        this.status = DiscStatus.AVAILABLE;
    }

    public void allocate() {
        if (this.status != DiscStatus.AVAILABLE) {
            throw new IllegalStateException("Disc not available: " + this.status);
        }
        this.status = DiscStatus.ALLOCATED;
        addEvent(DiscAllocatedEvent.builder()
                .discId(discId)
                .build());
    }

    public void confirmMoved(DriveId driveId, TaskId taskId, TaskType taskType, RobotId robotId) {
        addEvent(DiscLoadedToDriveEvent.builder()
                .discId(discId)
                .driveId(driveId)
                .taskId(taskId)
                .taskType(taskType)
                .robotId(robotId)
                .build());
    }

    public void confirmReturned(TaskId taskId, TaskType taskType) {
        DiscId capturedDiscId = this.discId;
        this.status = DiscStatus.AVAILABLE;
        addEvent(DiscReturnedToSlotEvent.builder()
                .discId(capturedDiscId)
                .taskId(taskId)
                .taskType(taskType)
                .build());
    }
}
