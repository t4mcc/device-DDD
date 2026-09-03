package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.drive.DriveLoadedDiscEvent;
import org.dxy.domain.event.drive.DriveOccupiedEvent;
import org.dxy.domain.event.drive.DriveReleasedEvent;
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

    public boolean canLoad(Disc disc) {
        return this.status == DriveStatus.IDLE && this.loadedDiscId == null;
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
     * <p>注意：此方法仅设置 loadedDiscId，不改变 status。
     * 调用方应通过 occupy() 或在 Domain Service 中管理 status。</p>
     */
    public void loadDisc(DiscId discId) {
        this.loadedDiscId = discId;
        addEvent(DriveLoadedDiscEvent.builder()
                .driveId(driveId)
                .discId(discId)
                .build());
    }

    /**
     * 释放光驱（空闲数量 +1）。
     */
    public void unload() {
        this.status = DriveStatus.IDLE;
        this.loadedDiscId = null;
        addEvent(DriveReleasedEvent.builder()
                .driveId(driveId)
                .build());
    }
}
