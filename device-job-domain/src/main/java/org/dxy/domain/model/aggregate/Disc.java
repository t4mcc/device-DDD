package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.disc.*;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.DiscStatus;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Disc extends Aggregate {

    private DiscId discId;
    private DiscStatus status;
    private DeviceId deviceId;
    private Long magazineId;
    private Long slotIndex;
    private DriveId currentDriveId;
    private DiscPosition currentPosition;

    public void assign(DriveId driveId) {
        this.status = DiscStatus.ALLOCATED;
        this.currentDriveId = driveId;
        addEvent(DiscAssignedEvent.builder()
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    public void bind(DiscPosition source) {
        this.status = DiscStatus.ALLOCATED;
        this.currentPosition = source;
        addEvent(DiscBoundEvent.builder()
                .discId(discId)
                .source(source)
                .build());
    }

    public void loadTo(DriveId driveId) {
        this.status = DiscStatus.IN_DRIVE;
        this.currentDriveId = driveId;
        addEvent(DiscLoadedEvent.builder()
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    public void unload() {
        this.status = DiscStatus.AVAILABLE;
        this.currentDriveId = null;
        addEvent(DiscUnloadedEvent.builder()
                .discId(discId)
                .build());
    }

    public void returnTo(DiscPosition target) {
        this.status = DiscStatus.AVAILABLE;
        this.currentDriveId = null;
        this.currentPosition = target;
        addEvent(DiscReturnedEvent.builder()
                .discId(discId)
                .target(target)
                .build());
    }

    public boolean canMoveTo() {
        return this.status == DiscStatus.AVAILABLE || this.status == DiscStatus.ALLOCATED;
    }
}
