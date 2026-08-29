package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.drive.DriveOccupiedEvent;
import org.dxy.domain.event.drive.DriveReleasedEvent;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.DriveStatus;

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

    public boolean isIdle() {
        return status == DriveStatus.IDLE;
    }

    public DiscId currentDisc() {
        return loadedDiscId;
    }

    /**
     * 占用光驱（空闲数量 -1）。
     */
    public void occupy() {
        if (status != DriveStatus.IDLE) {
            throw new IllegalStateException("Drive is not idle, cannot occupy");
        }
        this.status = DriveStatus.BUSY;
        addEvent(DriveOccupiedEvent.builder()
                .driveId(driveId)
                .build());
    }

    /**
     * 装入光盘（移盘完成），记录当前盘片。
     */
    public void loadDisc(DiscId discId) {
        this.status = DriveStatus.BUSY;
        this.loadedDiscId = discId;
    }

    /**
     * 释放光驱（空闲数量 +1）。
     */
    public void unload(BurnId burnId) {
        this.status = DriveStatus.IDLE;
        this.loadedDiscId = null;
        addEvent(DriveReleasedEvent.builder()
                .burnId(burnId)
                .driveId(driveId)
                .build());
    }
}
