package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.disc.DiscAllocatedEvent;
import org.dxy.domain.event.disc.DiscReturnedEvent;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.type.constant.DiscStatus;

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
     * 归还光盘到槽位（可用数量 +1）。
     */
    public void returnToSlot(BurnId burnId) {
        this.status = DiscStatus.AVAILABLE;
        addEvent(DiscReturnedEvent.builder()
                .burnId(burnId)
                .discId(discId)
                .build());
    }
}
