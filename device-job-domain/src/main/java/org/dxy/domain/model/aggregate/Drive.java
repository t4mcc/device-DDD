package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.drive.*;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.DriveStatus;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Drive extends Aggregate {

    private DriveId driveId;
    private Long deviceId;
    private DriveStatus status;
    private DiscId loadedDiscId;

    public static Drive create(DriveId driveId, Long deviceId) {
        return Drive.builder()
                .driveId(driveId)
                .deviceId(deviceId)
                .status(DriveStatus.IDLE)
                .build();
    }

    public static Drive load(DriveId driveId, Long deviceId, DriveStatus status, DiscId loadedDiscId) {
        return Drive.builder()
                .driveId(driveId)
                .deviceId(deviceId)
                .status(status)
                .loadedDiscId(loadedDiscId)
                .build();
    }

    public boolean isIdle() {
        return status == DriveStatus.IDLE;
    }

    public boolean canLoad() {
        return this.status == DriveStatus.IDLE && this.loadedDiscId == null;
    }

    public void reserve() {
        if (status != DriveStatus.IDLE) {
            throw new IllegalStateException("Drive is not idle, cannot reserve");
        }
        this.status = DriveStatus.BUSY;
        addEvent(DriveReservedEvent.builder()
                .driveId(driveId)
                .build());
    }

    public void loadDisc(DiscId discId) {
        this.loadedDiscId = discId;
        addEvent(DriveLoadedDiscEvent.builder()
                .driveId(driveId)
                .discId(discId)
                .build());
    }

    public void release() {
        this.status = DriveStatus.IDLE;
        this.loadedDiscId = null;
        addEvent(DriveReleasedEvent.builder()
                .driveId(driveId)
                .build());
    }

    public void changeStatus(DriveStatus newStatus) {
        DriveStatus oldStatus = this.status;
        this.status = newStatus;
        addEvent(DriveStatusChangedEvent.builder()
                .driveId(driveId)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .build());
    }
}
