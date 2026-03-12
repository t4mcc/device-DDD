package org.dxy.domain.model.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.SlotId;
import org.dxy.type.constant.LocationType;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/12 21:27
 */
@Getter
@AllArgsConstructor
public class DiscLocation {

    private final LocationType type;

    private final SlotId slotId;

    private final DriveId driveId;

    public static DiscLocation inSlot(SlotId slotId) {
        return new DiscLocation(LocationType.SLOT, slotId, null);
    }

    public static DiscLocation inDrive(DriveId driveId) {
        return new DiscLocation(LocationType.DRIVE, null, driveId);
    }
}
