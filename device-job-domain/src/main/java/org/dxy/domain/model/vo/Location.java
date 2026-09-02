package org.dxy.domain.model.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dxy.type.constant.LocationType;

/**
 * 物理位置值对象，抽象 DRIVE / SLOT / DRAWER。
 */
@Getter
@AllArgsConstructor
public class Location {

    private final LocationType type;
    private final Long resourceId;

    public static Location drive(Long resourceId) {
        return new Location(LocationType.DRIVE, resourceId);
    }

    public static Location slot(Long resourceId) {
        return new Location(LocationType.SLOT, resourceId);
    }

    public static Location drawer(Long resourceId) {
        return new Location(LocationType.DRAWER, resourceId);
    }
}
