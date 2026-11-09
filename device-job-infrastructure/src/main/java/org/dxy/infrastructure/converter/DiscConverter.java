package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.DiscAvailability;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscSerialNumber;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.DiscStatus;
import org.dxy.type.po.DiscPO;
import org.springframework.stereotype.Component;

/**
 * 转换器：Disc 聚合 ↔ DiscPO（位置用类型化 {@link DiscLocation} 表达）。
 */
@Component
public class DiscConverter {

    private static final String TYPE_MAGAZINE = "IN_MAGAZINE_SLOT";
    private static final String TYPE_DRIVE = "IN_DRIVE";
    private static final String TYPE_CARRIED = "CARRIED";
    private static final String TYPE_UNKNOWN = "UNKNOWN";

    public DiscPO toPO(Disc disc) {
        DiscLocation home = disc.getHomeLocation();
        DiscLocation cur = disc.getCurrentLocation();
        return DiscPO.builder()
                .id(disc.getDiscId().value())
                .discCode(disc.getDiscCode())
                .serialNumber(disc.getSerialNumber() != null ? disc.getSerialNumber().value() : null)
                .model(disc.getModel() != null ? disc.getModel().getModel() : null)
                .usedCapacity(disc.getUsedCapacity())
                .availability(disc.getAvailability() != null ? disc.getAvailability().name() : null)
                .homeMagazineId(magazineIdOf(home))
                .homeSlotIndex(slotIndexOf(home))
                .currentType(typeOf(cur))
                .currentMagazineId(magazineIdOf(cur))
                .currentSlotIndex(slotIndexOf(cur))
                .currentDriveId(driveIdOf(cur))
                .status(disc.getStatus() != null ? disc.getStatus().name() : null)
                .deviceId(disc.getDeviceId() != null ? disc.getDeviceId().value() : null)
                .build();
    }

    public Disc toDomain(DiscPO po) {
        if (po == null) {
            return null;
        }
        DiscLocation home = toLocation(TYPE_MAGAZINE, po.getHomeMagazineId(), po.getHomeSlotIndex(), null);
        DiscLocation current = toLocation(po.getCurrentType(), po.getCurrentMagazineId(), po.getCurrentSlotIndex(), po.getCurrentDriveId());
        return Disc.load(
                DiscId.builder().value(po.getId()).build(),
                po.getDiscCode(),
                po.getSerialNumber() != null ? new DiscSerialNumber(po.getSerialNumber()) : null,
                DiscModel.fromModelOrNull(po.getModel()),
                po.getUsedCapacity() != null ? po.getUsedCapacity() : 0L,
                po.getAvailability() != null ? DiscAvailability.valueOf(po.getAvailability())
                        : DiscAvailability.PENDING,
                home,
                po.getStatus() != null ? DiscStatus.valueOf(po.getStatus()) : DiscStatus.IN_LIBRARY,
                current,
                po.getDeviceId() != null ? DeviceId.builder().value(po.getDeviceId()).build() : null
        );
    }

    private Long magazineIdOf(DiscLocation location) {
        return location instanceof DiscLocation.InMagazineSlot slot ? slot.magazineId().value() : null;
    }

    private Integer slotIndexOf(DiscLocation location) {
        return location instanceof DiscLocation.InMagazineSlot slot ? slot.discSlot() : null;
    }

    private Long driveIdOf(DiscLocation location) {
        return location instanceof DiscLocation.InDrive drive ? drive.driveId().value() : null;
    }

    private String typeOf(DiscLocation location) {
        if (location instanceof DiscLocation.InMagazineSlot) {
            return TYPE_MAGAZINE;
        }
        if (location instanceof DiscLocation.InDrive) {
            return TYPE_DRIVE;
        }
        if (location instanceof DiscLocation.Carried) {
            return TYPE_CARRIED;
        }
        return TYPE_UNKNOWN;
    }

    private DiscLocation toLocation(String type, Long magazineId, Integer slotIndex, Long driveId) {
        if (TYPE_DRIVE.equals(type)) {
            return new DiscLocation.InDrive(DriveId.builder().value(driveId).build());
        }
        if (TYPE_CARRIED.equals(type)) {
            return new DiscLocation.Carried();
        }
        if (TYPE_MAGAZINE.equals(type) && magazineId != null && slotIndex != null) {
            return new DiscLocation.InMagazineSlot(MagazineId.builder().value(magazineId).build(), slotIndex);
        }
        return new DiscLocation.Unknown();
    }
}
