package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.disc.DiscAllocatedEvent;
import org.dxy.domain.event.disc.DiscLoadedEvent;
import org.dxy.domain.event.disc.DiscReturnedEvent;
import org.dxy.domain.event.disc.DiscUnloadedEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.type.constant.DiscStatus;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Disc extends Aggregate {

    private DiscId discId;
    private DiscStatus status;
    private DeviceId deviceId;
    private MagazineId magazineId;
    private DriveId currentDriveId;

    /**
     * 分配光盘（可用数量 -1）。
     */
    public void allocate() {
        if (this.status != DiscStatus.AVAILABLE) {
            throw new IllegalStateException("Disc not available: " + this.status);
        }
        this.status = DiscStatus.ALLOCATED;
        addEvent(DiscAllocatedEvent.builder()
                .discId(discId)
                .build());
    }

    /**
     * 装入光盘到光驱。
     */
    public void loadTo(DriveId driveId) {
        if (this.status != DiscStatus.AVAILABLE && this.status != DiscStatus.ALLOCATED) {
            throw new IllegalStateException("Disc not available for loading: " + this.status);
        }
        this.status = DiscStatus.IN_DRIVE;
        this.currentDriveId = driveId;
        addEvent(DiscLoadedEvent.builder()
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    /**
     * 从光驱卸出。
     */
    public void unload() {
        if (this.status != DiscStatus.IN_DRIVE) {
            throw new IllegalStateException("Disc not in drive, cannot unload: " + this.status);
        }
        this.status = DiscStatus.AVAILABLE;
        this.currentDriveId = null;
        addEvent(DiscUnloadedEvent.builder()
                .discId(discId)
                .build());
    }

    /**
     * 归还光盘到槽位（可用数量 +1）。
     */
    public void returnToSlot() {
        this.status = DiscStatus.AVAILABLE;
        this.currentDriveId = null;
        addEvent(DiscReturnedEvent.builder()
                .discId(discId)
                .build());
    }

    /**
     * 业务校验：能否搬到目标光驱。
     */
    public boolean canMoveTo(Drive target) {
        return this.status == DiscStatus.AVAILABLE || this.status == DiscStatus.ALLOCATED;
    }
}
